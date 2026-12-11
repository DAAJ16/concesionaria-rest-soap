package edu.uio.concesionaria.venta.dto;

import edu.uio.concesionaria.venta.model.Venta;

import java.math.BigDecimal;
import java.time.LocalDate;

/** JSON de salida de /api/v1/ventas. */
public record VentaResponse(Long id, long vehiculoId, String vin, String vehiculo, String vendedor,
                            String compradorCedula, String compradorNombre, LocalDate fechaVenta,
                            BigDecimal precioFinal) {

    public static VentaResponse de(Venta v) {
        return new VentaResponse(v.id(), v.vehiculoId(), v.vin(), v.vehiculo(), v.vendedor(), v.compradorCedula(),
                v.compradorNombre(), v.fechaVenta(), v.precioFinal());
    }
}
