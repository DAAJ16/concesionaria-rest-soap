package edu.uio.concesionaria.marca.repository;

import edu.uio.concesionaria.marca.model.Marca;

import java.util.List;
import java.util.Optional;

/** Acceso a datos de marcas (SOLID: D, el servicio depende de esta interfaz). */
public interface MarcaRepository {

    List<Marca> findAll();

    boolean existsById(long id);

    /** Busca sin distinguir mayúsculas: el sistema externo envía la marca por su nombre. */
    Optional<Marca> findByNombre(String nombre);
}
