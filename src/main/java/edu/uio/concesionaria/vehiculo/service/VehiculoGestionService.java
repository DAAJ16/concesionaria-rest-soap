package edu.uio.concesionaria.vehiculo.service;

import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;

/** Escrituras de vehículos. REST y SOAP llaman a este mismo servicio. */
public interface VehiculoGestionService {

    Vehiculo registrar(VehiculoDatos datos, Origen origen);

    Vehiculo actualizar(long id, VehiculoDatos datos);

    void eliminar(long id);
}
