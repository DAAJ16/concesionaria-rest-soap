package edu.uio.concesionaria.shared.exception;

/**
 * La operación viola una regla del negocio (por ejemplo, vender un vehículo ya vendido o
 * eliminar uno que tiene una venta). REST responde 409 y SOAP un Fault "Client".
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(mensaje, null);
    }

    public ReglaNegocioException(String mensaje, String campo) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
