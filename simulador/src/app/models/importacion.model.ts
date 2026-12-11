export type TipoError = 'ARCHIVO' | 'FORMATO' | 'DUPLICADO' | 'BASE_DATOS';

export type EstadoImportacion =
  | 'EN_COLA'
  | 'PROCESANDO'
  | 'COMPLETADA'
  | 'COMPLETADA_CON_ERRORES'
  | 'FALLIDA';

export interface TablaImportable {
  nombre: string;
  descripcion: string;
  columnas: string[];
  opcionales: string[];
  ignoradas: string[];
}

export interface ErrorFila {
  fila: number;
  tipo: TipoError;
  motivo: string;
}

/** Estado y estadísticas reales de una importación (los calcula el backend). */
export interface ResumenImportacion {
  id: string;
  tabla: string;
  archivo: string;
  tamanoBytes: number;
  usuario: string;
  estado: EstadoImportacion;
  mensaje: string;
  totalRegistros: number;
  procesados: number;
  insertados: number;
  errores: number;
  erroresPorTipo: Partial<Record<TipoError, number>>;
  primerErrorPorTipo: Partial<Record<TipoError, ErrorFila>>;
  porcentaje: number;
  duracionMs: number;
  registrosPorSegundo: number;
  creadaEn: string;
  iniciadaEn: string | null;
  finalizadaEn: string | null;
  detalleErrores: ErrorFila[];
  detalleLimite: number;
}
