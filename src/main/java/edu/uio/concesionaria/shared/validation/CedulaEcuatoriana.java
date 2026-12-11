package edu.uio.concesionaria.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Bean Validation: la cédula ecuatoriana debe ser válida (módulo 10). Un valor vacío se
 * acepta aquí y lo rechaza @NotBlank, para no repetir dos mensajes en el mismo campo.
 */
@Documented
@Constraint(validatedBy = CedulaEcuatorianaConstraintValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface CedulaEcuatoriana {

    String message() default "La cédula no es válida.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
