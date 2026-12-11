package edu.uio.concesionaria.shared.exception;

/**
 * Se intentó guardar un dato que ya existe (VIN, placa, usuario, cédula). REST lo responde
 * como 409 y SOAP como Fault "Client". El campo, si se conoce, permite marcar el error en el
 * formulario.
 */
public class DatosDuplicadosException extends RuntimeException {

    private final String campo;

    public DatosDuplicadosException(String mensaje) {
        this(mensaje, null);
    }

    public DatosDuplicadosException(String mensaje, String campo) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
