package edu.uio.concesionaria.importacion.service;

import edu.uio.concesionaria.importacion.csv.CsvMalFormadoException;
import edu.uio.concesionaria.importacion.csv.LectorCsv;
import edu.uio.concesionaria.importacion.csv.RegistroCsv;
import edu.uio.concesionaria.importacion.importador.ClavesRegistradas;
import edu.uio.concesionaria.importacion.importador.DatoInvalidoException;
import edu.uio.concesionaria.importacion.importador.ImportadorTabla;
import edu.uio.concesionaria.importacion.model.Importacion;
import edu.uio.concesionaria.importacion.model.TablaImportable;
import edu.uio.concesionaria.importacion.model.TipoError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.BatchUpdateException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Procesa un archivo CSV: lo lee registro por registro, valida cada fila con las reglas de
 * su tabla, descarta duplicados y guarda las filas válidas en PostgreSQL por lotes.
 *
 * Usa la misma conexión (DataSource) que el resto del proyecto. Cada lote de 1.000 filas
 * se inserta en una transacción con JDBC batch; si PostgreSQL rechaza alguna fila del lote,
 * se deshace el lote y se reintenta fila por fila para indicar exactamente cuál falló.
 */
@Component
public class EjecutorImportacion {

    static final int TAMANO_LOTE = 1000;
    private static final Logger log = LoggerFactory.getLogger(EjecutorImportacion.class);

    private final DataSource dataSource;

    public EjecutorImportacion(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Fila válida pendiente de insertar, con su número de fila para reportar errores. */
    private record Pendiente<T>(long fila, T dato) {
    }

    public <T> void ejecutar(Importacion importacion, Path archivo, ImportadorTabla<T> importador) {
        String fallo = null;
        try {
            Charset codificacion = detectarCodificacion(archivo);
            char separador = detectarSeparador(archivo, codificacion);
            importacion.iniciar(contarRegistros(archivo, codificacion, separador));
            fallo = procesar(importacion, archivo, codificacion, separador, importador);
        } catch (CsvMalFormadoException e) {
            importacion.registrarError(e.getFila(), TipoError.ARCHIVO, e.getMessage());
            fallo = "Error en el archivo CSV en la fila " + e.getFila() + ": " + e.getMessage();
        } catch (SQLException e) {
            log.error("Importación {}: error de base de datos", importacion.getId(), e);
            fallo = "No se pudo trabajar con la base de datos: " + mensajeSql(e);
        } catch (IOException e) {
            log.error("Importación {}: no se pudo leer el archivo", importacion.getId(), e);
            fallo = "No se pudo leer el archivo: " + e.getMessage();
        } catch (RuntimeException e) {
            log.error("Importación {}: error inesperado", importacion.getId(), e);
            fallo = "Error inesperado durante la importación: " + e.getMessage();
        } finally {
            importacion.finalizar(fallo);
        }
    }

    /** Devuelve null si el archivo se recorrió completo, o el motivo si hubo que detenerse. */
    private <T> String procesar(Importacion importacion, Path archivo, Charset codificacion, char separador,
                                ImportadorTabla<T> importador) throws IOException, SQLException {
        try (LectorCsv lector = new LectorCsv(abrir(archivo, codificacion), separador)) {
            RegistroCsv cabecera = lector.siguiente();
            while (cabecera != null && cabecera.vacio()) {
                cabecera = lector.siguiente();
            }
            if (cabecera == null) {
                importacion.registrarError(1, TipoError.ARCHIVO, "El archivo está vacío.");
                return "Error en el archivo CSV: el archivo está vacío.";
            }
            String problemaCabecera = validarCabecera(cabecera, importador.definicion());
            if (problemaCabecera != null) {
                importacion.registrarError(cabecera.fila(), TipoError.ARCHIVO, problemaCabecera);
                return "Error en el archivo CSV (cabecera, fila " + cabecera.fila() + "): " + problemaCabecera;
            }
            List<String> columnas = cabecera.campos().stream().map(EjecutorImportacion::normalizarColumna).toList();

            try (Connection conexion = dataSource.getConnection()) {
                ClavesRegistradas claves = new ClavesRegistradas();
                importador.cargarClavesExistentes(conexion, claves);
                List<Pendiente<T>> lote = new ArrayList<>(TAMANO_LOTE);

                RegistroCsv registro;
                while ((registro = lector.siguiente()) != null) {
                    if (registro.vacio()) {
                        continue;
                    }
                    importacion.sumarProcesado();
                    T dato = validarFila(importacion, importador, registro, columnas);
                    if (dato == null) {
                        continue;
                    }
                    String duplicado = claves.reservar(importador.clavesUnicas(dato), registro.fila());
                    if (duplicado != null) {
                        importacion.registrarError(registro.fila(), TipoError.DUPLICADO, duplicado);
                        continue;
                    }
                    lote.add(new Pendiente<>(registro.fila(), dato));
                    if (lote.size() == TAMANO_LOTE) {
                        insertarLote(conexion, importacion, importador, lote);
                    }
                }
                insertarLote(conexion, importacion, importador, lote);
            }
        }
        return null;
    }

    private <T> T validarFila(Importacion importacion, ImportadorTabla<T> importador,
                              RegistroCsv registro, List<String> columnas) {
        if (registro.problema() != null) {
            importacion.registrarError(registro.fila(), TipoError.FORMATO, registro.problema());
            return null;
        }
        if (registro.campos().size() != columnas.size()) {
            importacion.registrarError(registro.fila(), TipoError.FORMATO, "La fila tiene "
                    + registro.campos().size() + " valores y la cabecera tiene " + columnas.size() + " columnas.");
            return null;
        }
        Map<String, String> valores = new HashMap<>();
        for (int i = 0; i < columnas.size(); i++) {
            valores.put(columnas.get(i), registro.campos().get(i));
        }
        try {
            return importador.validar(valores);
        } catch (DatoInvalidoException e) {
            importacion.registrarError(registro.fila(), TipoError.FORMATO, e.getMessage());
            return null;
        }
    }

    private <T> void insertarLote(Connection conexion, Importacion importacion, ImportadorTabla<T> importador,
                                  List<Pendiente<T>> lote) throws SQLException {
        if (lote.isEmpty()) {
            return;
        }
        try {
            conexion.setAutoCommit(false);
            try (PreparedStatement ps = conexion.prepareStatement(importador.sqlInsercion())) {
                for (Pendiente<T> p : lote) {
                    importador.asignar(ps, p.dato());
                    ps.addBatch();
                }
                int[] resultados = ps.executeBatch();
                conexion.commit();
                long ok = 0;
                for (int i = 0; i < resultados.length; i++) {
                    if (resultados[i] == 0) {
                        importacion.registrarError(lote.get(i).fila(), TipoError.DUPLICADO,
                                "Registro duplicado: otro proceso ingresó el mismo registro durante la importación.");
                    } else if (resultados[i] > 0 || resultados[i] == Statement.SUCCESS_NO_INFO) {
                        ok++;
                    }
                }
                importacion.sumarInsertados(ok);
            }
        } catch (SQLException e) {
            deshacer(conexion);
            if (conexionPerdida(conexion, e)) {
                throw e;
            }
            insertarUnoPorUno(conexion, importacion, importador, lote);
        } finally {
            conexion.setAutoCommit(true);
            lote.clear();
        }
    }

    /** Reintento fila por fila para identificar qué registro rechazó PostgreSQL y por qué. */
    private <T> void insertarUnoPorUno(Connection conexion, Importacion importacion, ImportadorTabla<T> importador,
                                       List<Pendiente<T>> lote) throws SQLException {
        conexion.setAutoCommit(true);
        try (PreparedStatement ps = conexion.prepareStatement(importador.sqlInsercion())) {
            for (Pendiente<T> p : lote) {
                try {
                    importador.asignar(ps, p.dato());
                    if (ps.executeUpdate() == 0) {
                        importacion.registrarError(p.fila(), TipoError.DUPLICADO,
                                "Registro duplicado: otro proceso ingresó el mismo registro durante la importación.");
                    } else {
                        importacion.sumarInsertados(1);
                    }
                } catch (SQLException e) {
                    if (conexionPerdida(conexion, e)) {
                        throw e;
                    }
                    boolean duplicado = "23505".equals(e.getSQLState());
                    importacion.registrarError(p.fila(), duplicado ? TipoError.DUPLICADO : TipoError.BASE_DATOS,
                            (duplicado ? "Registro duplicado según PostgreSQL: " : "PostgreSQL no pudo ingresar el registro: ")
                                    + mensajeSql(e));
                }
            }
        }
    }

    private static String validarCabecera(RegistroCsv cabecera, TablaImportable tabla) {
        List<String> columnas = cabecera.campos().stream().map(EjecutorImportacion::normalizarColumna).toList();
        Set<String> vistas = new HashSet<>();
        for (String columna : columnas) {
            if (columna.isEmpty()) {
                return "Hay una columna sin nombre en la cabecera.";
            }
            if (!vistas.add(columna)) {
                return "La columna \"" + columna + "\" está repetida en la cabecera.";
            }
            if (!tabla.columnas().contains(columna) && !tabla.ignoradas().contains(columna)) {
                return "La columna \"" + columna + "\" no existe en la tabla " + tabla.nombre()
                        + ". Columnas esperadas: " + String.join(", ", tabla.columnas()) + ".";
            }
        }
        List<String> faltantes = tabla.columnas().stream()
                .filter(c -> !tabla.opcionales().contains(c) && !vistas.contains(c))
                .toList();
        if (!faltantes.isEmpty()) {
            return "Faltan columnas obligatorias para la tabla " + tabla.nombre() + ": " + String.join(", ", faltantes)
                    + ". ¿Seleccionó la tabla correcta?";
        }
        return null;
    }

    private static String normalizarColumna(String nombre) {
        return nombre == null ? "" : nombre.trim().toLowerCase(Locale.ROOT);
    }

    /** UTF-8 si el archivo es válido en UTF-8; si no, Windows-1252 (CSV guardado desde Excel). */
    private static Charset detectarCodificacion(Path archivo) throws IOException {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try (Reader reader = new InputStreamReader(Files.newInputStream(archivo), decoder)) {
            char[] buffer = new char[64 * 1024];
            while (reader.read(buffer) != -1) {
                // solo se comprueba que todo el archivo sea UTF-8 válido
            }
            return StandardCharsets.UTF_8;
        } catch (CharacterCodingException e) {
            return Charset.forName("windows-1252");
        }
    }

    private static char detectarSeparador(Path archivo, Charset codificacion) throws IOException {
        try (BufferedReader reader = abrir(archivo, codificacion)) {
            return LectorCsv.detectarSeparador(reader.readLine());
        }
    }

    /** Cuenta los registros de datos (sin la cabecera ni las filas vacías) para mostrar el progreso. */
    private static long contarRegistros(Path archivo, Charset codificacion, char separador) throws IOException {
        long total = 0;
        boolean cabecera = true;
        try (LectorCsv lector = new LectorCsv(abrir(archivo, codificacion), separador)) {
            RegistroCsv registro;
            while ((registro = lector.siguiente()) != null) {
                if (registro.vacio()) {
                    continue;
                }
                if (cabecera) {
                    cabecera = false;
                } else {
                    total++;
                }
            }
        }
        return total;
    }

    private static BufferedReader abrir(Path archivo, Charset codificacion) throws IOException {
        return new BufferedReader(new InputStreamReader(Files.newInputStream(archivo), codificacion), 64 * 1024);
    }

    private static void deshacer(Connection conexion) {
        try {
            conexion.rollback();
        } catch (SQLException ignorada) {
            // la conexión ya no responde; se informa con la excepción original
        }
    }

    private static boolean conexionPerdida(Connection conexion, SQLException e) {
        String estado = e.getSQLState();
        if (estado != null && estado.startsWith("08")) {
            return true;
        }
        try {
            return conexion.isClosed() || !conexion.isValid(2);
        } catch (SQLException ex) {
            return true;
        }
    }

    /** Mensaje de PostgreSQL en una sola línea, sin el prefijo "ERROR:". */
    static String mensajeSql(SQLException e) {
        SQLException causa = e instanceof BatchUpdateException b && b.getNextException() != null ? b.getNextException() : e;
        String mensaje = causa.getMessage() == null ? causa.getClass().getSimpleName() : causa.getMessage();
        return mensaje.replaceFirst("^(ERROR|ERRO|FATAL):\\s*", "").replaceAll("\\s*\\R\\s*", " ").trim();
    }
}
