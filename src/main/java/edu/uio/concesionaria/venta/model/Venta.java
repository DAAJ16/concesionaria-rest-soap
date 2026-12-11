package edu.uio.concesionaria.venta.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Venta registrada. "vehiculo" es la descripción (marca, modelo y año) traída con JOIN. */
public record Venta(
        Long id,
        long vehiculoId,
        String vin,
        String vehiculo,
        String vendedor,
        String compradorCedula,
        String compradorNombre,
        LocalDate fechaVenta,
        BigDecimal precioFinal
) {
}
