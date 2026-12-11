import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { validarCedula } from './cedula.validator';

/** Mismas expresiones que las anotaciones de Bean Validation del backend (VehiculoDatos, VentaDatos). */
export const PATRON_NOMBRE = /^\s*\p{L}[\p{L}\p{M} .'-]*$/u;
export const PATRON_USUARIO = /^\s*[A-Za-z0-9._-]{3,50}\s*$/;
/** 17 caracteres, letras y números, sin I, O ni Q (ISO 3779). */
export const PATRON_VIN = /^\s*[A-HJ-NPR-Za-hj-npr-z0-9]{17}\s*$/;
/** Placa de Ecuador: 3 letras, guion opcional y 3 o 4 números. */
export const PATRON_PLACA = /^\s*([A-Za-z]{3}-?[0-9]{3,4})?\s*$/;
export const PATRON_COLOR = /^\s*\p{L}[\p{L}\p{M} ]*$/u;
/** Hasta 8 cifras enteras y 2 decimales (NUMERIC(10,2)). */
export const PATRON_PRECIO = /^\d{1,8}(\.\d{1,2})?$/;
export const PATRON_ENTERO = /^\d+$/;

/** Validator de Reactive Forms: cédula ecuatoriana (módulo 10). */
export const cedulaValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const valor = (control.value ?? '').toString();
  if (!valor.trim()) {
    return null; // lo informa Validators.required
  }
  const motivo = validarCedula(valor);
  return motivo ? { cedula: motivo } : null;
};

/** Fecha local de hoy en formato AAAA-MM-DD (lo que usa <input type="date">). */
export function hoy(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/** La fecha debe estar entre "desde" y hoy. Las fechas AAAA-MM-DD se comparan como texto. */
export function fechaEntre(desde: () => string, etiquetaDesde: string): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const v = (control.value ?? '').toString();
    if (!v) {
      return null;
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(v)) {
      return { fecha: 'Escribe una fecha válida.' };
    }
    if (v > hoy()) {
      return { fecha: 'La fecha no puede ser futura.' };
    }
    if (v < desde()) {
      return { fecha: `La fecha no puede ser anterior a ${etiquetaDesde}.` };
    }
    return null;
  };
}

/** 2000000 → "2.000.000", pero un año (1990) queda sin punto. */
function cifra(n: number): string {
  return Math.abs(n) >= 10000 ? n.toLocaleString('es-EC') : String(n);
}

/** Primer mensaje de error de un control, listo para mostrar debajo del campo. */
export function mensajeError(control: AbstractControl | null, etiqueta: string, formato?: string): string | null {
  const e = control?.errors;
  if (!e) {
    return null;
  }
  if (e['servidor']) return e['servidor'];
  if (e['required']) return `${etiqueta} es obligatorio.`;
  if (e['cedula']) return e['cedula'];
  if (e['fecha']) return e['fecha'];
  if (e['maxlength']) return `${etiqueta} no debe superar ${e['maxlength'].requiredLength} caracteres.`;
  if (e['minlength']) return `${etiqueta} debe tener al menos ${e['minlength'].requiredLength} caracteres.`;
  if (e['min']) return `${etiqueta} debe ser ${cifra(e['min'].min)} o mayor.`;
  if (e['max']) return `${etiqueta} debe ser ${cifra(e['max'].max)} o menor.`;
  if (e['pattern']) return formato ?? `${etiqueta} no tiene un formato válido.`;
  return `${etiqueta} no es válido.`;
}
