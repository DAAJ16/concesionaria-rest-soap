package edu.uio.concesionaria.shared.api;

import java.time.Instant;
import java.util.Map;

/**
 * Cuerpo JSON de todos los errores de la API REST.
 *
 * @param estado  código HTTP (400, 401, 404, 409, 500)
 * @param error   nombre corto del error
 * @param mensaje explicación para el usuario
 * @param ruta    URL que se llamó
 * @param fecha   momento del error
 * @param campos  error de cada campo del formulario (vacío si no aplica)
 */
public record ApiError(int estado, String error, String mensaje, String ruta, Instant fecha,
                       Map<String, String> campos) {
}
