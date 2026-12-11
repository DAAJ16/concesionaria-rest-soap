package edu.uio.concesionaria.shared.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Los datos recibidos no cumplen las reglas de negocio (REST: 400, SOAP: Client fault).
 * Puede traer el error de cada campo (campo -> mensaje) para mostrarlo junto al campo.
 */
public class DatosInvalidosException extends RuntimeException {

    private final Map<String, String> campos;

    public DatosInvalidosException(String mensaje) {
        this(mensaje, Map.of());
    }

    public DatosInvalidosException(String mensaje, Map<String, String> campos) {
        super(mensaje);
        this.campos = Collections.unmodifiableMap(new LinkedHashMap<>(campos)); // conserva el orden del formulario
    }

    public Map<String, String> getCampos() {
        return campos;
    }
}
