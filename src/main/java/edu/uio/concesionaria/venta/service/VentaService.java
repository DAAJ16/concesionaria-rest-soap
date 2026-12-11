package edu.uio.concesionaria.venta.service;

import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.venta.dto.VentaDatos;
import edu.uio.concesionaria.venta.model.Venta;

public interface VentaService {

    Pagina<Venta> listar(int pagina, int tamano);

    Venta obtener(long id);

    /** Registra la venta del vehículo a nombre del vendedor que inició sesión. */
    Venta registrar(VentaDatos datos, String vendedor);
}
