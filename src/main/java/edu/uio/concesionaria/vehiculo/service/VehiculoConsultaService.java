package edu.uio.concesionaria.vehiculo.service;

import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;

import java.util.List;

/** Consultas de vehículos (SOLID: I, separado de las escrituras). */
public interface VehiculoConsultaService {

    List<Vehiculo> listar();

    Pagina<Vehiculo> buscar(FiltroVehiculos filtro);

    Vehiculo obtener(long id);

    /** Operación "consultar" del sistema externo: por el VIN (clave natural). */
    Vehiculo obtenerPorVin(String vin);
}
