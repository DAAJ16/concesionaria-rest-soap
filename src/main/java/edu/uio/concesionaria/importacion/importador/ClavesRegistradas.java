package edu.uio.concesionaria.importacion.importador;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Valores únicos ya usados: los que existen en la base de datos y los de las filas
 * anteriores del mismo archivo. Permite indicar exactamente por qué una fila es duplicada.
 */
public class ClavesRegistradas {

    /** Marca de "ya existía en la base de datos" (las filas del archivo empiezan en 2). */
    private static final long EN_BASE_DE_DATOS = 0;

    private final Map<String, Map<String, Long>> porColumna = new HashMap<>();

    /** Agrega un valor que ya existe en la tabla. */
    public void agregarExistente(String columna, String valor) {
        if (valor != null) {
            porColumna.computeIfAbsent(columna, k -> new HashMap<>()).put(valor, EN_BASE_DE_DATOS);
        }
    }

    /**
     * Reserva los valores únicos de una fila.
     *
     * @return null si ninguno estaba usado, o el motivo del duplicado
     */
    public String reservar(List<ClaveUnica> claves, long fila) {
        for (ClaveUnica clave : claves) {
            Long previa = porColumna.getOrDefault(clave.columna(), Map.of()).get(clave.valor());
            if (previa != null) {
                return previa == EN_BASE_DE_DATOS
                        ? "Registro duplicado: " + clave.etiqueta() + " " + clave.valor() + " ya existe en la base de datos."
                        : "Registro duplicado: " + clave.etiqueta() + " " + clave.valor()
                          + " ya aparece en la fila " + previa + " del archivo.";
            }
        }
        for (ClaveUnica clave : claves) {
            porColumna.computeIfAbsent(clave.columna(), k -> new HashMap<>()).put(clave.valor(), fila);
        }
        return null;
    }
}
