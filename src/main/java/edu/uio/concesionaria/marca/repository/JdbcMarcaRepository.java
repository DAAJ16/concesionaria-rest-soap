package edu.uio.concesionaria.marca.repository;

import edu.uio.concesionaria.marca.model.Marca;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcMarcaRepository implements MarcaRepository {

    private final JdbcClient jdbc;

    public JdbcMarcaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Marca> findAll() {
        return jdbc.sql("SELECT id, nombre, pais_origen FROM marca ORDER BY nombre")
                .query((rs, n) -> new Marca(rs.getLong("id"), rs.getString("nombre"), rs.getString("pais_origen")))
                .list();
    }

    @Override
    public boolean existsById(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM marca WHERE id = :id)").param("id", id)
                .query(Boolean.class).single();
    }

    @Override
    public Optional<Marca> findByNombre(String nombre) {
        return jdbc.sql("SELECT id, nombre, pais_origen FROM marca WHERE lower(nombre) = lower(:nombre)")
                .param("nombre", nombre == null ? "" : nombre.trim())
                .query((rs, n) -> new Marca(rs.getLong("id"), rs.getString("nombre"), rs.getString("pais_origen")))
                .optional();
    }
}
