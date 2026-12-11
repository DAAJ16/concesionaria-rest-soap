package edu.uio.concesionaria.venta.repository;

import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.venta.model.Venta;

import java.util.Optional;

public interface VentaRepository {

    Pagina<Venta> listar(int pagina, int tamano);

    Optional<Venta> findById(long id);

    /**
     * Registra la venta y marca el vehículo como VENDIDO en una sola transacción:
     * o se hacen los dos cambios, o ninguno. Devuelve el id de la venta.
     */
    long registrar(Venta venta, String vendedor);
}
