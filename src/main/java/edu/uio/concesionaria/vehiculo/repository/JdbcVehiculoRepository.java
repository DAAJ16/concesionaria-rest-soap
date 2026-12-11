package edu.uio.concesionaria.vehiculo.repository;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.ReglaNegocioException;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.vehiculo.model.EstadoVehiculo;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementación PostgreSQL con JdbcClient. Todos los valores van como parámetros (:nombre),
 * nunca concatenados: así no hay inyección SQL.
 */
@Repository
public class JdbcVehiculoRepository implements VehiculoRepository {

    /** Vehículo + nombre de su marca (JOIN con la tabla relacionada). */
    private static final String SELECT = """
            SELECT v.id, v.vin, v.placa, v.marca_id, m.nombre AS marca, v.modelo, v.anio, v.color, v.kilometraje,
                   v.precio, v.fecha_ingreso, v.estado, v.origen
            FROM vehiculo v JOIN marca m ON m.id = v.marca_id""";

    private final JdbcClient jdbc;

    public JdbcVehiculoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Vehiculo> findAll() {
        return jdbc.sql(SELECT + " ORDER BY v.id").query(this::mapear).list();
    }

    @Override
    public Pagina<Vehiculo> buscar(FiltroVehiculos f) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        Map<String, Object> params = new LinkedHashMap<>();
        if (f.buscar() != null && !f.buscar().isBlank()) {
            where.append(" AND (v.vin LIKE :texto OR coalesce(v.placa, '') LIKE :texto OR upper(v.modelo) LIKE :texto"
                    + " OR upper(m.nombre) LIKE :texto)");
            params.put("texto", "%" + f.buscar().trim().toUpperCase() + "%");
        }
        if (f.marcaId() != null) {
            where.append(" AND v.marca_id = :marca");
            params.put("marca", f.marcaId());
        }
        if (f.estado() != null && !f.estado().isBlank()) {
            where.append(" AND v.estado = :estado");
            params.put("estado", f.estado().trim().toUpperCase());
        }
        long total = jdbc.sql("SELECT COUNT(*) FROM vehiculo v JOIN marca m ON m.id = v.marca_id" + where)
                .params(params).query(Long.class).single();
        List<Vehiculo> elementos = jdbc.sql(SELECT + where + " ORDER BY v.id DESC LIMIT :limite OFFSET :desde")
                .params(params)
                .param("limite", f.tamano())
                .param("desde", (long) f.pagina() * f.tamano())
                .query(this::mapear).list();
        return new Pagina<>(elementos, total);
    }

    @Override
    public Optional<Vehiculo> findById(long id) {
        return jdbc.sql(SELECT + " WHERE v.id = :id").param("id", id).query(this::mapear).optional();
    }

    @Override
    public Optional<Vehiculo> findByVin(String vin) {
        return jdbc.sql(SELECT + " WHERE v.vin = :vin").param("vin", vin).query(this::mapear).optional();
    }

    @Override
    public boolean existsByVin(String vin, Long excluirId) {
        return existe("vin", vin, excluirId);
    }

    @Override
    public boolean existsByPlaca(String placa, Long excluirId) {
        return placa != null && existe("placa", placa, excluirId);
    }

    @Override
    public long insert(Vehiculo v) {
        try {
            return jdbc.sql("""
                    INSERT INTO vehiculo (vin, placa, marca_id, modelo, anio, color, kilometraje, precio,
                                          fecha_ingreso, estado, origen)
                    VALUES (:vin, :placa, :marca, :modelo, :anio, :color, :km, :precio, :fecha, :estado, :origen)
                    RETURNING id""")
                    .params(parametros(v))
                    .param("origen", v.origen().name())
                    .query(Long.class)
                    .single();
        } catch (DuplicateKeyException e) {
            throw traducirDuplicado(e);
        }
    }

    @Override
    public boolean update(Vehiculo v) {
        try {
            return jdbc.sql("""
                    UPDATE vehiculo SET vin = :vin, placa = :placa, marca_id = :marca, modelo = :modelo, anio = :anio,
                           color = :color, kilometraje = :km, precio = :precio, fecha_ingreso = :fecha, estado = :estado
                    WHERE id = :id""")
                    .params(parametros(v))
                    .param("id", v.id())
                    .update() > 0;
        } catch (DuplicateKeyException e) {
            throw traducirDuplicado(e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        try {
            return jdbc.sql("DELETE FROM vehiculo WHERE id = :id").param("id", id).update() > 0;
        } catch (DataIntegrityViolationException e) {
            // La FK venta.vehiculo_id impide borrar un vehículo vendido (última barrera: la base de datos).
            throw new ReglaNegocioException("No se puede eliminar un vehículo que ya tiene una venta registrada.");
        }
    }

    private boolean existe(String columna, String valor, Long excluirId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM vehiculo WHERE " + columna + " = :v AND id <> :id)")
                .param("v", valor)
                .param("id", excluirId == null ? -1L : excluirId)
                .query(Boolean.class)
                .single();
    }

    private static Map<String, Object> parametros(Vehiculo v) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("vin", v.vin());
        p.put("placa", v.placa());
        p.put("marca", v.marcaId());
        p.put("modelo", v.modelo());
        p.put("anio", v.anio());
        p.put("color", v.color());
        p.put("km", v.kilometraje());
        p.put("precio", v.precio());
        p.put("fecha", v.fechaIngreso());
        p.put("estado", v.estado().name());
        return p;
    }

    // UNIQUE de PostgreSQL resolvió una carrera entre dos peticiones simultáneas.
    private static DatosDuplicadosException traducirDuplicado(DuplicateKeyException e) {
        String detalle = String.valueOf(e.getMostSpecificCause().getMessage());
        return detalle.contains("placa")
                ? new DatosDuplicadosException("Ya existe un vehículo con esa placa.", "placa")
                : new DatosDuplicadosException("Ya existe un vehículo con ese VIN.", "vin");
    }

    private Vehiculo mapear(ResultSet rs, int fila) throws SQLException {
        return new Vehiculo(
                rs.getLong("id"),
                rs.getString("vin"),
                rs.getString("placa"),
                rs.getLong("marca_id"),
                rs.getString("marca"),
                rs.getString("modelo"),
                rs.getInt("anio"),
                rs.getString("color"),
                rs.getInt("kilometraje"),
                rs.getBigDecimal("precio"),
                rs.getObject("fecha_ingreso", java.time.LocalDate.class),
                EstadoVehiculo.valueOf(rs.getString("estado")),
                Origen.valueOf(rs.getString("origen")));
    }
}
