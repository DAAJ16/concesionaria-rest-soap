package edu.uio.concesionaria.vehiculo.repository;

import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;

import java.util.List;
import java.util.Optional;

/** Acceso a datos de vehículos (SOLID: D). Las pruebas usan una implementación en memoria. */
public interface VehiculoRepository {

    List<Vehiculo> findAll();

    Pagina<Vehiculo> buscar(FiltroVehiculos filtro);

    Optional<Vehiculo> findById(long id);

    Optional<Vehiculo> findByVin(String vin);

    boolean existsByVin(String vin, Long excluirId);

    boolean existsByPlaca(String placa, Long excluirId);

    long insert(Vehiculo vehiculo);

    boolean update(Vehiculo vehiculo);

    boolean deleteById(long id);
}
