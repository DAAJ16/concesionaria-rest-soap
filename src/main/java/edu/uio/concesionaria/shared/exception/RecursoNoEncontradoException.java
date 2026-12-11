package edu.uio.concesionaria.shared.exception;

/** Se pidió un registro que no existe (REST: 404, SOAP: Client fault). */
public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
