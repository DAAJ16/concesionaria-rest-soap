package edu.uio.concesionaria.importacion.model;

/**
 * Error de una fila concreta del archivo.
 *
 * @param fila   número de fila en el CSV (la cabecera es la fila 1)
 * @param tipo   categoría del error
 * @param motivo explicación para el usuario
 */
public record ErrorFila(long fila, TipoError tipo, String motivo) {
}
