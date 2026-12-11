package edu.uio.concesionaria.shared.validation;

import edu.uio.concesionaria.shared.exception.DatosInvalidosException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Convierte texto (lo que llega por SOAP o en una fila CSV) a número o fecha. Si el texto no
 * es válido lanza DatosInvalidosException indicando el campo, en vez de un error genérico.
 * Un texto vacío devuelve null: las anotaciones @NotNull del DTO dan el mensaje "obligatorio".
 */
public final class Conversion {

    private Conversion() {
    }

    public static Integer entero(String valor, String campo, String etiqueta) {
        if (vacio(valor)) {
            return null;
        }
        try {
            return Integer.valueOf(valor.trim());
        } catch (NumberFormatException e) {
            throw invalido(campo, etiqueta + " debe ser un número entero (llegó \"" + valor.trim() + "\").");
        }
    }

    public static BigDecimal decimal(String valor, String campo, String etiqueta) {
        if (vacio(valor)) {
            return null;
        }
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException e) {
            throw invalido(campo, etiqueta + " debe ser un número con punto decimal, por ejemplo 18990.50 (llegó \""
                    + valor.trim() + "\").");
        }
    }

    /** Fecha en formato AAAA-MM-DD. Rechaza fechas imposibles como 2025-02-30. */
    public static LocalDate fecha(String valor, String campo, String etiqueta) {
        if (vacio(valor)) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException e) {
            throw invalido(campo, etiqueta + " debe ser una fecha válida con formato AAAA-MM-DD (llegó \""
                    + valor.trim() + "\").");
        }
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    private static DatosInvalidosException invalido(String campo, String mensaje) {
        return new DatosInvalidosException(mensaje, Map.of(campo, mensaje));
    }
}
