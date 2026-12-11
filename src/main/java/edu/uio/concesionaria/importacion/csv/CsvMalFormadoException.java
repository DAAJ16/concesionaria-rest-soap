package edu.uio.concesionaria.importacion.csv;

/** El archivo no se puede seguir leyendo como CSV (por ejemplo, comillas sin cerrar). */
public class CsvMalFormadoException extends RuntimeException {

    private final long fila;

    public CsvMalFormadoException(long fila, String mensaje) {
        super(mensaje);
        this.fila = fila;
    }

    public long getFila() {
        return fila;
    }
}
