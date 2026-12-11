/** Cuerpo de error uniforme del backend (RestExceptionHandler). */
export interface ApiError {
  estado: number;
  error: string;
  mensaje: string;
  ruta: string;
  fecha: string;
  /** Mensaje por campo (errores de Bean Validation o datos duplicados). */
  campos: Record<string, string>;
}

/** Catálogo de marcas (tabla relacionada con vehiculo). */
export interface Marca {
  id: number;
  nombre: string;
  paisOrigen: string;
}
