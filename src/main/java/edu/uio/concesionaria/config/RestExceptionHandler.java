package edu.uio.concesionaria.config;

import edu.uio.concesionaria.shared.api.ApiError;
import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.NoAutenticadoException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.exception.ReglaNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import tools.jackson.databind.DatabindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manejador global de errores REST: traduce cada excepción a su código HTTP y responde
 * siempre un ApiError. Los errores de Bean Validation llegan campo por campo.
 *
 * 400 datos inválidos · 401 sin token · 404 no existe · 409 duplicado · 500 inesperado
 */
@RestControllerAdvice(basePackages = "edu.uio.concesionaria")
public class RestExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    /** @Valid en el DTO: un mensaje por campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> beanValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        // Bean Validation no garantiza el orden: se ordena como los campos del DTO (orden del formulario).
        List<String> orden = ordenDeCampos(e.getBindingResult().getTarget());
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparingInt((FieldError f) -> {
                    int i = orden.indexOf(f.getField());
                    return i < 0 ? Integer.MAX_VALUE : i;
                }))
                .forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return cuerpo(HttpStatus.BAD_REQUEST, "Revise los campos marcados.", request, campos);
    }

    @ExceptionHandler(DatosInvalidosException.class)
    public ResponseEntity<ApiError> invalido(DatosInvalidosException e, HttpServletRequest request) {
        return cuerpo(HttpStatus.BAD_REQUEST, e.getMessage(), request, e.getCampos());
    }

    @ExceptionHandler(NoAutenticadoException.class)
    public ResponseEntity<ApiError> noAutenticado(NoAutenticadoException e, HttpServletRequest request) {
        return cuerpo(HttpStatus.UNAUTHORIZED, e.getMessage(), request, Map.of());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ApiError> noEncontrado(RecursoNoEncontradoException e, HttpServletRequest request) {
        return cuerpo(HttpStatus.NOT_FOUND, e.getMessage(), request, Map.of());
    }

    @ExceptionHandler(DatosDuplicadosException.class)
    public ResponseEntity<ApiError> duplicado(DatosDuplicadosException e, HttpServletRequest request) {
        Map<String, String> campos = e.getCampo() != null ? Map.of(e.getCampo(), e.getMessage()) : campoDuplicado(e.getMessage());
        return cuerpo(HttpStatus.CONFLICT, e.getMessage(), request, campos);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ApiError> reglaNegocio(ReglaNegocioException e, HttpServletRequest request) {
        return cuerpo(HttpStatus.CONFLICT, e.getMessage(), request,
                e.getCampo() != null ? Map.of(e.getCampo(), e.getMessage()) : Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> jsonInvalido(HttpMessageNotReadableException e, HttpServletRequest request) {
        // Un valor con tipo equivocado (fecha imposible como 2025-02-30, texto en un número) se
        // marca en su campo, igual que un error de Bean Validation.
        for (Throwable c = e.getCause(); c != null; c = c.getCause()) {
            if (c instanceof DatabindException d && !d.getPath().isEmpty()) {
                String campo = d.getPath().getLast().getPropertyName();
                if (campo != null) {
                    String mensaje = MENSAJES_TIPO.getOrDefault(campo, "El valor de este campo no es válido.");
                    return cuerpo(HttpStatus.BAD_REQUEST, mensaje, request, Map.of(campo, mensaje));
                }
            }
        }
        return cuerpo(HttpStatus.BAD_REQUEST, "El JSON enviado no es válido.", request, Map.of());
    }

    private static final Map<String, String> MENSAJES_TIPO = Map.of(
            "fechaIngreso", "La fecha de ingreso no es una fecha válida (formato AAAA-MM-DD).",
            "fechaVenta", "La fecha de venta no es una fecha válida (formato AAAA-MM-DD).",
            "anio", "El año debe ser un número entero.",
            "kilometraje", "El kilometraje debe ser un número entero.",
            "precio", "El precio debe ser un número.",
            "precioFinal", "El precio final debe ser un número.",
            "marcaId", "La marca es obligatoria.",
            "vehiculoId", "Seleccione el vehículo.");

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> parametroInvalido(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        return cuerpo(HttpStatus.BAD_REQUEST, "El parámetro '" + e.getName() + "' no es válido.", request, Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> rutaInexistente(NoResourceFoundException e, HttpServletRequest request) {
        return cuerpo(HttpStatus.NOT_FOUND, "La ruta no existe.", request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> inesperado(Exception e, HttpServletRequest request) {
        log.error("Error inesperado", e);
        return cuerpo(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor.", request, Map.of());
    }

    /** El 409 por correo o cédula repetidos también se marca en su campo del formulario. */
    private Map<String, String> campoDuplicado(String mensaje) {
        String m = mensaje == null ? "" : mensaje.toLowerCase();
        if (m.contains("cédula")) {
            return Map.of("cedula", mensaje);
        }
        if (m.contains("usuario")) {
            return Map.of("username", mensaje);
        }
        return Map.of();
    }

    private ResponseEntity<ApiError> cuerpo(HttpStatus estado, String mensaje, HttpServletRequest request,
                                            Map<String, String> campos) {
        return ResponseEntity.status(estado).body(new ApiError(estado.value(), estado.getReasonPhrase(), mensaje,
                request.getRequestURI(), Instant.now(), campos));
    }

    private static List<String> ordenDeCampos(Object dto) {
        if (dto == null) {
            return List.of();
        }
        Class<?> tipo = dto.getClass();
        return tipo.isRecord()
                ? Arrays.stream(tipo.getRecordComponents()).map(c -> c.getName()).toList()
                : Arrays.stream(tipo.getDeclaredFields()).map(f -> f.getName()).toList();
    }
}
