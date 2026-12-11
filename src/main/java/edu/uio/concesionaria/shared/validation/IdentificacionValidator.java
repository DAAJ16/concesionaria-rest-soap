package edu.uio.concesionaria.shared.validation;

import java.util.Optional;

/**
 * Contrato para validar un documento de identidad.
 *
 * SOLID:
 *  - O (abierto/cerrado): se puede agregar otro validador (RUC, pasaporte) sin tocar los servicios.
 *  - D (inversión de dependencias): los servicios dependen de esta interfaz, no de la implementación.
 */
public interface IdentificacionValidator {

    /** Devuelve el motivo por el que el documento no es válido, o vacío si es válido. */
    Optional<String> motivoInvalidez(String documento);

    /** Quita espacios; nunca devuelve null. */
    default String normalizar(String documento) {
        return documento == null ? "" : documento.trim();
    }
}
