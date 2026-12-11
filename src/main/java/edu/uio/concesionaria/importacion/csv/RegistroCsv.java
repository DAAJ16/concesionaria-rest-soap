package edu.uio.concesionaria.importacion.csv;

import java.util.List;

/**
 * Un registro leído del archivo CSV.
 *
 * @param fila     número de registro dentro del archivo (la cabecera es la fila 1)
 * @param campos   valores de las columnas, en el orden del archivo
 * @param problema descripción de un error de formato en la fila, o null si está bien formada
 */
public record RegistroCsv(long fila, List<String> campos, String problema) {

    /** true si la fila está vacía (solo saltos de línea o espacios). */
    public boolean vacio() {
        return problema == null && campos.size() == 1 && campos.get(0).isBlank();
    }
}
