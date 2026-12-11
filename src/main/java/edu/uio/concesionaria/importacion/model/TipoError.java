package edu.uio.concesionaria.importacion.model;

/** Categorías de error de una importación; cada una genera su propia notificación. */
public enum TipoError {
    /** El archivo no es un CSV válido o no tiene las columnas esperadas. */
    ARCHIVO,
    /** Un valor no cumple el formato o las reglas de la tabla. */
    FORMATO,
    /** El registro ya existe en la base de datos o está repetido en el archivo. */
    DUPLICADO,
    /** PostgreSQL rechazó el registro al insertarlo. */
    BASE_DATOS
}
