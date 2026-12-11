package edu.uio.concesionaria.shared.validation;

import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aplica las anotaciones de Bean Validation de un DTO desde la capa de servicio. Así lo que llega
 * por SOAP o por la carga CSV pasa exactamente por las mismas reglas que REST (@Valid).
 * Los errores salen en el orden de los campos del DTO, que es el orden del formulario.
 */
@Component
public class ValidadorBean {

    private final Validator validator;

    public ValidadorBean(Validator validator) {
        this.validator = validator;
    }

    /** Lanza DatosInvalidosException con un mensaje por campo si el DTO no cumple sus anotaciones. */
    public <T> void validar(T dto, String nombreDato) {
        if (dto == null) {
            throw new DatosInvalidosException("Los datos " + nombreDato + " son obligatorios.");
        }
        Map<String, String> campos = errores(dto);
        if (!campos.isEmpty()) {
            throw new DatosInvalidosException(String.join(" ", campos.values()), campos);
        }
    }

    public <T> Map<String, String> errores(T dto) {
        List<String> orden = dto.getClass().isRecord()
                ? Arrays.stream(dto.getClass().getRecordComponents()).map(c -> c.getName()).toList()
                : List.of();
        Map<String, String> campos = new LinkedHashMap<>();
        validator.validate(dto).stream()
                .sorted((a, b) -> Integer.compare(posicion(orden, a), posicion(orden, b)))
                .forEach(v -> campos.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return campos;
    }

    private static int posicion(List<String> orden, ConstraintViolation<?> v) {
        int i = orden.indexOf(v.getPropertyPath().toString());
        return i < 0 ? Integer.MAX_VALUE : i;
    }
}
