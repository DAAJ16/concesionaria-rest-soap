package edu.uio.concesionaria.shared;

import edu.uio.concesionaria.shared.validation.CedulaEcuatorianaValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CedulaEcuatorianaValidatorTest {

    private final CedulaEcuatorianaValidator validator = new CedulaEcuatorianaValidator();

    @Test
    void aceptaCedulasValidas() {
        assertTrue(validator.motivoInvalidez("0931811087").isEmpty());
        assertTrue(validator.motivoInvalidez("1710034065").isEmpty());
        assertTrue(validator.motivoInvalidez(" 1713175071 ").isEmpty());
    }

    @Test
    void rechazaCedulasInvalidas() {
        assertFalse(validator.motivoInvalidez(null).isEmpty());
        assertFalse(validator.motivoInvalidez("093181108").isEmpty());
        assertFalse(validator.motivoInvalidez("09318110a7").isEmpty());
        assertFalse(validator.motivoInvalidez("2531811087").isEmpty());
        assertFalse(validator.motivoInvalidez("0031811087").isEmpty());
        assertFalse(validator.motivoInvalidez("0931811088").isEmpty());
    }
}
