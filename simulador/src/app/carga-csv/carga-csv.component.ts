import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse, HttpEventType } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subscription, switchMap, takeWhile, timer } from 'rxjs';
import { ImportacionService } from '../soap/importacion.service';
import {
  ErrorFila,
  EstadoImportacion,
  ResumenImportacion,
  TablaImportable,
  TipoError
} from '../models/importacion.model';

/** Archivo elegido por el usuario, analizado en el navegador antes de subirlo. */
interface ArchivoElegido {
  file: File;
  registros: number;
  columnas: string[];
}

interface Aviso {
  id: number;
  tipo: 'ok' | 'bad' | 'warn';
  titulo: string;
  texto: string;
}

const TAMANO_MAXIMO = 60 * 1024 * 1024;
const TERMINADOS: EstadoImportacion[] = ['COMPLETADA', 'COMPLETADA_CON_ERRORES', 'FALLIDA'];

@Component({
  selector: 'app-carga-csv',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './carga-csv.component.html',
  styleUrl: './carga-csv.component.css'
})
export class CargaCsvComponent implements OnInit {
  private readonly importacionService = inject(ImportacionService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly numero = new Intl.NumberFormat('es-EC');
  private readonly decimal = new Intl.NumberFormat('es-EC', { maximumFractionDigits: 1 });

  readonly tiposError: TipoError[] = ['ARCHIVO', 'FORMATO', 'DUPLICADO', 'BASE_DATOS'];

  tablas = signal<TablaImportable[]>([]);
  tablaSeleccionada = signal<string>('');
  archivo = signal<ArchivoElegido | null>(null);
  analizando = signal<boolean>(false);
  arrastrando = signal<boolean>(false);
  subiendo = signal<boolean>(false);
  progresoSubida = signal<number>(0);

  actual = signal<ResumenImportacion | null>(null);
  recientes = signal<ResumenImportacion[]>([]);
  filtroTipo = signal<TipoError | ''>('');
  avisos = signal<Aviso[]>([]);

  private seguimiento: Subscription | null = null;
  private notificadas = new Set<string>();
  private siguienteAviso = 1;

  definicionTabla = computed(() => this.tablas().find((t) => t.nombre === this.tablaSeleccionada()) ?? null);

  /** Diferencias entre la cabecera del archivo y las columnas de la tabla elegida. */
  diferenciasColumnas = computed(() => {
    const tabla = this.definicionTabla();
    const archivo = this.archivo();
    if (!tabla || !archivo) {
      return null;
    }
    const enArchivo = archivo.columnas.map((c) => c.trim().toLowerCase());
    const faltan = tabla.columnas.filter((c) => !tabla.opcionales.includes(c) && !enArchivo.includes(c));
    const sobran = enArchivo.filter((c) => !tabla.columnas.includes(c) && !tabla.ignoradas.includes(c));
    return faltan.length || sobran.length ? { faltan, sobran } : null;
  });

  puedeImportar = computed(() =>
    !!this.tablaSeleccionada() && !!this.archivo() && !this.analizando() && !this.subiendo() && !this.enCurso()
  );

  enCurso = computed(() => {
    const a = this.actual();
    return !!a && !TERMINADOS.includes(a.estado);
  });

  erroresFiltrados = computed<ErrorFila[]>(() => {
    const a = this.actual();
    const tipo = this.filtroTipo();
    if (!a) {
      return [];
    }
    return tipo ? a.detalleErrores.filter((e) => e.tipo === tipo) : a.detalleErrores;
  });

  ngOnInit(): void {
    this.importacionService.tablas()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (tablas) => {
          this.tablas.set(tablas);
          if (!this.tablaSeleccionada() && tablas.length) {
            // Por defecto, la tabla principal (vehiculo); si no estuviera, la primera.
            this.tablaSeleccionada.set((tablas.find((t) => t.nombre === 'vehiculo') ?? tablas[0]).nombre);
          }
        },
        error: (err: HttpErrorResponse) =>
          this.avisar('bad', 'No se cargaron las tablas', this.mensajeError(err, 'Compruebe que el servidor esté encendido.'))
      });

    this.importacionService.recientes()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lista) => {
          this.recientes.set(lista);
          // Si al volver a esta sección hay una carga en curso, se sigue mostrando su avance.
          const activa = lista.find((r) => !TERMINADOS.includes(r.estado));
          if (activa) {
            this.seguir(activa.id);
          }
        }
      });
  }

  // ---------- Selección del archivo ----------

  alElegirArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.analizar(file);
    }
  }

  alArrastrar(evento: DragEvent, encima: boolean): void {
    evento.preventDefault();
    this.arrastrando.set(encima);
  }

  alSoltar(evento: DragEvent): void {
    evento.preventDefault();
    this.arrastrando.set(false);
    const file = evento.dataTransfer?.files?.[0];
    if (file) {
      this.analizar(file);
    }
  }

  quitarArchivo(): void {
    this.archivo.set(null);
  }

  /** Lee el archivo en el navegador para mostrar cuántos registros y qué columnas trae. */
  private async analizar(file: File): Promise<void> {
    if (!file.name.toLowerCase().endsWith('.csv')) {
      this.avisar('bad', 'Error en el archivo CSV', `«${file.name}» no es un archivo CSV (debe terminar en .csv).`);
      return;
    }
    if (file.size === 0) {
      this.avisar('bad', 'Error en el archivo CSV', `«${file.name}» está vacío.`);
      return;
    }
    if (file.size > TAMANO_MAXIMO) {
      this.avisar('bad', 'Archivo demasiado grande', `«${file.name}» pesa ${this.tamano(file.size)}; el máximo es 60 MB.`);
      return;
    }
    this.analizando.set(true);
    try {
      const texto = await file.text();
      const { registros, columnas } = contarRegistros(texto);
      if (columnas.length === 0) {
        this.avisar('bad', 'Error en el archivo CSV', `«${file.name}» no tiene cabecera.`);
        this.archivo.set(null);
        return;
      }
      this.archivo.set({ file, registros, columnas });
    } catch {
      this.avisar('bad', 'Error en el archivo CSV', `No se pudo leer «${file.name}».`);
    } finally {
      this.analizando.set(false);
    }
  }

  // ---------- Importación ----------

  iniciar(): void {
    const archivo = this.archivo();
    const tabla = this.tablaSeleccionada();
    if (!archivo || !tabla || !this.puedeImportar()) {
      return;
    }
    this.subiendo.set(true);
    this.progresoSubida.set(0);
    this.filtroTipo.set('');
    this.importacionService.iniciar(tabla, archivo.file)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (evento) => {
          if (evento.type === HttpEventType.UploadProgress && evento.total) {
            this.progresoSubida.set(Math.round((evento.loaded / evento.total) * 100));
          } else if (evento.type === HttpEventType.Response && evento.body) {
            this.subiendo.set(false);
            this.archivo.set(null);
            this.actual.set(evento.body);
            this.seguir(evento.body.id);
          }
        },
        error: (err: HttpErrorResponse) => {
          this.subiendo.set(false);
          this.avisar('bad', 'No se pudo iniciar la importación', this.mensajeError(err, 'Error al subir el archivo.'));
        }
      });
  }

  /** Consulta el estado cada medio segundo hasta que la importación termina. */
  seguir(id: string): void {
    this.seguimiento?.unsubscribe();
    this.seguimiento = timer(0, 500)
      .pipe(
        switchMap(() => this.importacionService.consultar(id)),
        takeWhile((r) => !TERMINADOS.includes(r.estado), true),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe({
        next: (r) => {
          this.actual.set(r);
          if (TERMINADOS.includes(r.estado)) {
            this.notificar(r);
            this.cargarRecientes();
          }
        },
        error: (err: HttpErrorResponse) =>
          this.avisar('bad', 'No se pudo consultar el estado', this.mensajeError(err, 'Se perdió la conexión con el servidor.'))
      });
    this.cargarRecientes();
  }

  ver(item: ResumenImportacion): void {
    this.filtroTipo.set('');
    if (TERMINADOS.includes(item.estado)) {
      this.notificadas.add(item.id); // ya se notificó o es de otra visita: no repetir avisos
    }
    this.seguir(item.id);
  }

  private cargarRecientes(): void {
    this.importacionService.recientes()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: (lista) => this.recientes.set(lista) });
  }

  /** Avisos al terminar: éxito, error del archivo, formato, duplicados y rechazos de la base. */
  private notificar(r: ResumenImportacion): void {
    if (this.notificadas.has(r.id)) {
      return;
    }
    this.notificadas.add(r.id);
    const tiempo = this.duracion(r.duracionMs);

    if (r.estado === 'COMPLETADA') {
      this.avisar('ok', 'Importación completada',
        `${this.fmt(r.insertados)} registros ingresados en «${r.tabla}» en ${tiempo} (${this.fmtDec(r.registrosPorSegundo)} registros/s).`);
      return;
    }
    if (r.estado === 'FALLIDA') {
      const errorArchivo = r.primerErrorPorTipo.ARCHIVO;
      const detalle = errorArchivo ? `Fila ${this.fmt(errorArchivo.fila)}: ${errorArchivo.motivo}` : r.mensaje;
      this.avisar('bad', errorArchivo ? 'Error en el archivo CSV' : 'La importación no pudo terminar', detalle
        + (r.insertados ? ` Antes de detenerse se ingresaron ${this.fmt(r.insertados)} registros.` : ''));
    } else {
      this.avisar('warn', 'Importación completada con errores',
        `${this.fmt(r.insertados)} de ${this.fmt(r.procesados)} registros ingresados en ${tiempo}; ${this.fmt(r.errores)} con errores.`);
    }
    const titulos: Record<TipoError, string> = {
      ARCHIVO: 'Error en el archivo CSV',
      FORMATO: 'Datos con formato incorrecto',
      DUPLICADO: 'Registros duplicados',
      BASE_DATOS: 'Registros que no se pudieron ingresar'
    };
    for (const tipo of this.tiposError) {
      const cantidad = r.erroresPorTipo[tipo] ?? 0;
      const primero = r.primerErrorPorTipo[tipo];
      if (!cantidad || !primero || (tipo === 'ARCHIVO' && r.estado === 'FALLIDA')) {
        continue;
      }
      const otros = cantidad > 1 ? ` (y ${this.fmt(cantidad - 1)} más)` : '';
      this.avisar('bad', `${titulos[tipo]}: ${this.fmt(cantidad)}`, `Fila ${this.fmt(primero.fila)}: ${primero.motivo}${otros}`);
    }
  }

  // ---------- Avisos ----------

  avisar(tipo: Aviso['tipo'], titulo: string, texto: string): void {
    const aviso: Aviso = { id: this.siguienteAviso++, tipo, titulo, texto };
    this.avisos.update((lista) => [...lista, aviso].slice(-5));
    if (tipo === 'ok') {
      setTimeout(() => this.cerrarAviso(aviso.id), 8000);
    }
  }

  cerrarAviso(id: number): void {
    this.avisos.update((lista) => lista.filter((a) => a.id !== id));
  }

  // ---------- Formato ----------

  fmt(valor: number): string {
    return this.numero.format(valor ?? 0);
  }

  fmtDec(valor: number): string {
    return this.decimal.format(valor ?? 0);
  }

  duracion(ms: number): string {
    if (ms < 1000) {
      return `${ms} ms`;
    }
    const segundos = ms / 1000;
    if (segundos < 60) {
      return `${this.decimal.format(segundos)} s`;
    }
    const minutos = Math.floor(segundos / 60);
    return `${minutos} min ${String(Math.round(segundos % 60)).padStart(2, '0')} s`;
  }

  tamano(bytes: number): string {
    if (bytes < 1024) {
      return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
      return `${this.decimal.format(bytes / 1024)} KB`;
    }
    return `${this.decimal.format(bytes / (1024 * 1024))} MB`;
  }

  textoEstado(estado: EstadoImportacion): string {
    return {
      EN_COLA: 'En cola',
      PROCESANDO: 'Importando',
      COMPLETADA: 'Completada',
      COMPLETADA_CON_ERRORES: 'Con errores',
      FALLIDA: 'Fallida'
    }[estado];
  }

  textoTipo(tipo: TipoError): string {
    return {
      ARCHIVO: 'Archivo',
      FORMATO: 'Formato',
      DUPLICADO: 'Duplicado',
      BASE_DATOS: 'Base de datos'
    }[tipo];
  }

  private mensajeError(err: HttpErrorResponse, porDefecto: string): string {
    if (err.status === 0) {
      return 'No hay conexión con el servidor. Compruebe que Spring Boot esté encendido.';
    }
    const cuerpo = err.error as { mensaje?: string; error?: string } | null;
    return cuerpo?.mensaje ?? cuerpo?.error ?? porDefecto;
  }
}

/**
 * Cuenta los registros de datos de un CSV (sin la cabecera ni las filas vacías)
 * respetando campos entre comillas con comas o saltos de línea. Devuelve también la cabecera.
 */
export function contarRegistros(textoOriginal: string): { registros: number; columnas: string[] } {
  const texto = textoOriginal.charCodeAt(0) === 0xfeff ? textoOriginal.slice(1) : textoOriginal;
  const finPrimera = texto.search(/\r?\n/);
  const primeraLinea = finPrimera === -1 ? texto : texto.slice(0, finPrimera);
  const separador = (primeraLinea.match(/;/g)?.length ?? 0) > (primeraLinea.match(/,/g)?.length ?? 0) ? ';' : ',';

  let columnas: string[] = [];
  let campos: string[] = [];
  let campo = '';
  let separadores = 0;
  let contenido = false;
  let enComillas = false;
  let registros = 0;
  let cabeceraLeida = false;

  const cerrarRegistro = () => {
    const vacio = separadores === 0 && !contenido;
    if (!vacio) {
      if (!cabeceraLeida) {
        campos.push(campo);
        columnas = campos.map((c) => c.trim());
        cabeceraLeida = true;
      } else {
        registros++;
      }
    }
    campos = [];
    campo = '';
    separadores = 0;
    contenido = false;
  };

  for (let i = 0; i < texto.length; i++) {
    const c = texto[i];
    if (enComillas) {
      contenido = true;
      if (c === '"') {
        if (texto[i + 1] === '"') {
          campo += '"';
          i++;
        } else {
          enComillas = false;
        }
      } else if (!cabeceraLeida) {
        campo += c;
      }
    } else if (c === '"') {
      enComillas = true;
      contenido = true;
    } else if (c === separador) {
      separadores++;
      if (!cabeceraLeida) {
        campos.push(campo);
        campo = '';
      }
    } else if (c === '\n') {
      cerrarRegistro();
    } else if (c !== '\r') {
      if (c.trim() !== '') {
        contenido = true;
      }
      if (!cabeceraLeida) {
        campo += c;
      }
    }
  }
  if (contenido || separadores > 0) {
    cerrarRegistro();
  }
  return { registros, columnas };
}
