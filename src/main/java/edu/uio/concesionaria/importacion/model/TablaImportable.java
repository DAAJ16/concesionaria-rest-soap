package edu.uio.concesionaria.importacion.model;

import java.util.List;

/**
 * Descripción de una tabla que acepta carga masiva.
 *
 * @param nombre      nombre de la tabla en PostgreSQL
 * @param descripcion texto para el usuario
 * @param columnas    columnas que debe traer la cabecera del CSV
 * @param opcionales  columnas que pueden faltar (se usa el valor por defecto de la tabla)
 * @param ignoradas   columnas que se aceptan pero no se cargan (las genera la base de datos)
 */
public record TablaImportable(String nombre, String descripcion,
                              List<String> columnas, List<String> opcionales, List<String> ignoradas) {
}
