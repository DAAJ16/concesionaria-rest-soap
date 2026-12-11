package edu.uio.concesionaria.importacion.importador;

import java.util.Map;

/** Utilidades para leer y validar los valores de texto de una fila. */
final class Campos {

    private Campos() {
    }

    static String texto(Map<String, String> valores, String columna) {
        String valor = valores.get(columna);
        return valor == null ? "" : valor.trim();
    }

    static String obligatorio(Map<String, String> valores, String columna, int maximo) {
        String valor = texto(valores, columna);
        if (valor.isEmpty()) {
            throw new DatoInvalidoException("La columna " + columna + " es obligatoria y está vacía.");
        }
        return maximo(valor, columna, maximo);
    }

    static String maximo(String valor, String columna, int maximo) {
        if (valor.length() > maximo) {
            throw new DatoInvalidoException("La columna " + columna + " tiene " + valor.length()
                    + " caracteres; el máximo es " + maximo + ".");
        }
        return valor;
    }
}
