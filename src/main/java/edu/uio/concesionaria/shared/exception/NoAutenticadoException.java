package edu.uio.concesionaria.shared.exception;

/** Falta el token JWT o no es válido (REST: 401). */
public class NoAutenticadoException extends RuntimeException {

    public NoAutenticadoException(String mensaje) {
        super(mensaje);
    }
}
