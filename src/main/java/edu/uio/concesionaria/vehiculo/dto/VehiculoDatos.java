package edu.uio.concesionaria.vehiculo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO de entrada para crear o editar un vehículo. Lo usan los tres canales: REST (@Valid en el
 * controlador), SOAP y la carga CSV (VehiculoValidator aplica estas mismas anotaciones).
 */
public record VehiculoDatos(
        @NotBlank(message = "El VIN es obligatorio.")
        @Pattern(regexp = VehiculoDatos.VIN, message = "El VIN debe tener 17 caracteres: letras y números, sin I, O ni Q.")
        String vin,

        @Pattern(regexp = VehiculoDatos.PLACA, message = "La placa debe tener el formato ABC-1234 (3 letras y 3 o 4 números).")
        String placa,

        @NotNull(message = "La marca es obligatoria.")
        @Positive(message = "La marca es obligatoria.")
        Long marcaId,

        @NotBlank(message = "El modelo es obligatorio.")
        @Size(max = 60, message = "El modelo no debe superar 60 caracteres.")
        String modelo,

        @NotNull(message = "El año es obligatorio.")
        @Min(value = 1990, message = "El año debe estar entre 1990 y 2027.")
        @Max(value = 2027, message = "El año debe estar entre 1990 y 2027.")
        Integer anio,

        @NotBlank(message = "El color es obligatorio.")
        @Size(max = 30, message = "El color no debe superar 30 caracteres.")
        @Pattern(regexp = VehiculoDatos.COLOR, message = "El color solo puede tener letras y espacios.")
        String color,

        @NotNull(message = "El kilometraje es obligatorio.")
        @PositiveOrZero(message = "El kilometraje no puede ser negativo.")
        @Max(value = 2_000_000, message = "El kilometraje no debe superar 2.000.000 km.")
        Integer kilometraje,

        @NotNull(message = "El precio es obligatorio.")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor que 0.")
        @Digits(integer = 8, fraction = 2, message = "El precio admite hasta 8 cifras enteras y 2 decimales.")
        BigDecimal precio,

        @NotNull(message = "La fecha de ingreso es obligatoria.")
        @PastOrPresent(message = "La fecha de ingreso no puede ser futura.")
        LocalDate fechaIngreso,

        @Pattern(regexp = "^\\s*(DISPONIBLE|RESERVADO)?\\s*$",
                message = "El estado debe ser DISPONIBLE o RESERVADO; VENDIDO se asigna al registrar una venta.")
        String estado
) {
    /** 17 caracteres alfanuméricos sin I, O ni Q (ISO 3779). Se acepta en minúsculas y se guarda en mayúsculas. */
    public static final String VIN = "^\\s*[A-HJ-NPR-Za-hj-npr-z0-9]{17}\\s*$";
    /** Placa de Ecuador: 3 letras, guion opcional y 3 o 4 números. Vacía si el vehículo es nuevo. */
    public static final String PLACA = "^\\s*([A-Za-z]{3}-?[0-9]{3,4})?\\s*$";
    public static final String COLOR = "^\\s*\\p{L}[\\p{L}\\p{M} ]*$";
}
