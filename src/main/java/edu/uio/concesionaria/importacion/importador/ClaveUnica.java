package edu.uio.concesionaria.importacion.importador;

/**
 * Valor de una columna con restricción UNIQUE (o clave primaria).
 *
 * @param columna  nombre de la columna
 * @param etiqueta nombre legible para los mensajes ("la cédula", "el correo")
 * @param valor    valor ya normalizado
 */
public record ClaveUnica(String columna, String etiqueta, String valor) {
}
