package edu.uio.concesionaria.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Conecta @CedulaEcuatoriana con el mismo algoritmo que usa el resto del sistema. */
public class CedulaEcuatorianaConstraintValidator implements ConstraintValidator<CedulaEcuatoriana, String> {

    private final IdentificacionValidator validador = new CedulaEcuatorianaValidator();

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return validador.motivoInvalidez(valor).map(motivo -> {
            contexto.disableDefaultConstraintViolation();
            contexto.buildConstraintViolationWithTemplate(motivo).addConstraintViolation();
            return false;
        }).orElse(true);
    }
}
