package edu.uio.concesionaria.vehiculo.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Vehículo del inventario. "marca" es el nombre traído de la tabla relacionada (JOIN). */
public record Vehiculo(
        Long id,
        String vin,
        String placa,
        long marcaId,
        String marca,
        String modelo,
        int anio,
        String color,
        int kilometraje,
        BigDecimal precio,
        LocalDate fechaIngreso,
        EstadoVehiculo estado,
        Origen origen
) {
}
