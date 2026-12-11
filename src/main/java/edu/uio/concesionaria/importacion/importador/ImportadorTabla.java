package edu.uio.concesionaria.importacion.importador;

import edu.uio.concesionaria.importacion.model.TablaImportable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Reglas de importación de una tabla (patrón Strategy).
 *
 * SOLID:
 *  - O: para cargar otra tabla basta con agregar una implementación; el proceso de
 *    importación no cambia.
 *  - S: cada implementación solo sabe validar y guardar las filas de su tabla.
 *
 * @param <T> tipo de la fila ya validada
 */
public interface ImportadorTabla<T> {

    /** Columnas, descripción y opcionales de la tabla. */
    TablaImportable definicion();

    /** Carga en memoria los valores únicos que ya existen en la tabla. */
    void cargarClavesExistentes(Connection conexion, ClavesRegistradas claves) throws SQLException;

    /**
     * Convierte y valida una fila del CSV (columna -> valor).
     *
     * @throws DatoInvalidoException con el motivo, si algún valor no es válido
     */
    T validar(Map<String, String> valores);

    /** Valores con restricción UNIQUE de la fila, para detectar duplicados. */
    List<ClaveUnica> clavesUnicas(T fila);

    /** INSERT con ON CONFLICT DO NOTHING (devuelve 0 filas si otro proceso ganó la carrera). */
    String sqlInsercion();

    /** Asigna los parámetros del INSERT. */
    void asignar(PreparedStatement sentencia, T fila) throws SQLException;

    default String tabla() {
        return definicion().nombre();
    }
}
