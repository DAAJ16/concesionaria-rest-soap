package edu.uio.concesionaria.marca.service;

import edu.uio.concesionaria.marca.model.Marca;

import java.util.List;

public interface MarcaService {

    List<Marca> listar();

    /** Id de la marca por su nombre; si no existe lanza DatosInvalidosException (campo "marca"). */
    long idPorNombre(String nombre);
}
