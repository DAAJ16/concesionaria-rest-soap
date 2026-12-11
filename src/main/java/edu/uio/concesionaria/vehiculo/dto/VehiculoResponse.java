package edu.uio.concesionaria.vehiculo.dto;

import edu.uio.concesionaria.vehiculo.model.Vehiculo;

import java.math.BigDecimal;
import java.time.LocalDate;

/** JSON de salida de /api/v1/vehiculos (incluye el nombre de la marca de la tabla relacionada). */
public record VehiculoResponse(Long id, String vin, String placa, long marcaId, String marca, String modelo,
                               int anio, String color, int kilometraje, BigDecimal precio, LocalDate fechaIngreso,
                               String estado, String origen) {

    public static VehiculoResponse de(Vehiculo v) {
        return new VehiculoResponse(v.id(), v.vin(), v.placa(), v.marcaId(), v.marca(), v.modelo(), v.anio(),
                v.color(), v.kilometraje(), v.precio(), v.fechaIngreso(), v.estado().name(), v.origen().name());
    }
}
