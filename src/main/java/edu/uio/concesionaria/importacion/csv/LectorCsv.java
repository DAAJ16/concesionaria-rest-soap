package edu.uio.concesionaria.importacion.csv;

import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Lector de CSV (RFC 4180) que recorre el archivo registro por registro, sin cargarlo
 * completo en memoria, para poder procesar archivos de 100.000 filas o más.
 *
 * Soporta: campos entre comillas, comillas dobles escapadas (""), saltos de línea dentro
 * de comillas, finales de línea LF o CRLF, marca BOM de UTF-8 y separador coma o punto y coma
 * (Excel en español guarda con punto y coma).
 */
public final class LectorCsv implements Closeable {

    private static final int FIN = -1;
    private static final int SIN_PENDIENTE = -2;

    private final Reader reader;
    private final char separador;
    private long fila;
    private int pendiente = SIN_PENDIENTE;
    private boolean inicio = true;

    public LectorCsv(Reader reader, char separador) {
        this.reader = reader;
        this.separador = separador;
    }

    /** Elige el separador según la primera línea: punto y coma si hay más que comas. */
    public static char detectarSeparador(String primeraLinea) {
        if (primeraLinea == null) {
            return ',';
        }
        long comas = primeraLinea.chars().filter(c -> c == ',').count();
        long puntoYComa = primeraLinea.chars().filter(c -> c == ';').count();
        return puntoYComa > comas ? ';' : ',';
    }

    /**
     * Lee el siguiente registro, o devuelve null al llegar al final del archivo.
     *
     * @throws CsvMalFormadoException si un campo abre comillas y el archivo termina sin cerrarlas
     */
    public RegistroCsv siguiente() throws IOException {
        int c = leer();
        if (c == FIN) {
            return null;
        }
        fila++;
        long filaInicio = fila;
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean enComillas = false;
        boolean campoEntreComillas = false;
        String problema = null;

        while (true) {
            if (enComillas) {
                if (c == FIN) {
                    throw new CsvMalFormadoException(filaInicio,
                            "Hay unas comillas sin cerrar; el archivo terminó antes de cerrarlas.");
                }
                if (c == '"') {
                    int siguiente = leer();
                    if (siguiente == '"') {
                        campo.append('"');           // "" dentro de comillas = una comilla
                    } else {
                        enComillas = false;          // se cerró el campo entre comillas
                        c = siguiente;
                        continue;
                    }
                } else {
                    campo.append((char) c);
                }
            } else if (c == '"' && campo.isEmpty() && !campoEntreComillas) {
                enComillas = true;
                campoEntreComillas = true;
            } else if (c == separador) {
                campos.add(campo.toString());
                campo.setLength(0);
                campoEntreComillas = false;
            } else if (c == '\n' || c == FIN) {
                break;
            } else if (c == '\r') {
                int siguiente = leer();
                if (siguiente != '\n') {
                    pendiente = siguiente;
                }
                break;
            } else if (campoEntreComillas) {
                // Texto pegado después de cerrar comillas: "abc"x
                if (problema == null) {
                    problema = "Hay texto después de cerrar las comillas en la columna " + (campos.size() + 1) + ".";
                }
            } else {
                campo.append((char) c);
            }
            c = leer();
        }
        campos.add(campo.toString());
        return new RegistroCsv(filaInicio, campos, problema);
    }

    private int leer() throws IOException {
        int c;
        if (pendiente != SIN_PENDIENTE) {
            c = pendiente;
            pendiente = SIN_PENDIENTE;
        } else {
            c = reader.read();
        }
        if (inicio) {
            inicio = false;
            if (c == '﻿') {             // BOM de UTF-8 que agrega Excel
                return leer();
            }
        }
        return c;
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }
}
