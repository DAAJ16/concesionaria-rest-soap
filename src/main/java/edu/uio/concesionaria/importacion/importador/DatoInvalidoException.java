package edu.uio.concesionaria.importacion.importador;

/** Un valor de la fila no cumple el formato o las reglas de la tabla. */
public class DatoInvalidoException extends RuntimeException {
    public DatoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
