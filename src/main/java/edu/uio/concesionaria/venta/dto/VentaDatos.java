package edu.uio.concesionaria.venta.dto;

import edu.uio.concesionaria.shared.validation.CedulaEcuatoriana;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO de entrada para registrar una venta. El vendedor sale del JWT, no del cuerpo. */
public record VentaDatos(
        @NotNull(message = "Seleccione el vehículo.")
        @Positive(message = "Seleccione el vehículo.")
        Long vehiculoId,

        @NotBlank(message = "La cédula del comprador es obligatoria.")
        @CedulaEcuatoriana
        String compradorCedula,

        @NotBlank(message = "El nombre del comprador es obligatorio.")
        @Size(max = 120, message = "El nombre del comprador no debe superar 120 caracteres.")
        @Pattern(regexp = "^\\s*\\p{L}[\\p{L}\\p{M} .'-]*$",
                message = "El nombre del comprador solo puede tener letras, espacios, punto, apóstrofo o guion.")
        String compradorNombre,

        @NotNull(message = "La fecha de venta es obligatoria.")
        @PastOrPresent(message = "La fecha de venta no puede ser futura.")
        LocalDate fechaVenta,

        @NotNull(message = "El precio final es obligatorio.")
        @DecimalMin(value = "0.01", message = "El precio final debe ser mayor que 0.")
        @Digits(integer = 8, fraction = 2, message = "El precio final admite hasta 8 cifras enteras y 2 decimales.")
        BigDecimal precioFinal
) {
}
