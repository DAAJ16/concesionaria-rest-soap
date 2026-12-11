package edu.uio.concesionaria.venta.repository;

import edu.uio.concesionaria.shared.exception.ReglaNegocioException;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.venta.model.Venta;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Ventas con JDBC. El registro es la operación transaccional del proyecto ("todo o nada"):
 * se maneja la transacción a mano con setAutoCommit(false), commit y rollback.
 */
@Repository
public class JdbcVentaRepository implements VentaRepository {

    private static final String SELECT = """
            SELECT ve.id, ve.vehiculo_id, v.vin, m.nombre || ' ' || v.modelo || ' ' || v.anio AS vehiculo,
                   u.username AS vendedor, ve.comprador_cedula, ve.comprador_nombre, ve.fecha_venta, ve.precio_final
            FROM venta ve
            JOIN vehiculo v ON v.id = ve.vehiculo_id
            JOIN marca m ON m.id = v.marca_id
            JOIN usuarios u ON u.id = ve.usuario_id""";

    private final JdbcClient jdbc;
    private final DataSource dataSource;

    public JdbcVentaRepository(JdbcClient jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    @Override
    public Pagina<Venta> listar(int pagina, int tamano) {
        long total = jdbc.sql("SELECT COUNT(*) FROM venta").query(Long.class).single();
        List<Venta> elementos = jdbc.sql(SELECT + " ORDER BY ve.fecha_venta DESC, ve.id DESC LIMIT :limite OFFSET :desde")
                .param("limite", tamano)
                .param("desde", (long) pagina * tamano)
                .query(this::mapear).list();
        return new Pagina<>(elementos, total);
    }

    @Override
    public Optional<Venta> findById(long id) {
        return jdbc.sql(SELECT + " WHERE ve.id = :id").param("id", id).query(this::mapear).optional();
    }

    @Override
    public long registrar(Venta venta, String vendedor) {
        try (Connection cx = dataSource.getConnection()) {
            boolean autoCommitPrevio = cx.getAutoCommit();
            cx.setAutoCommit(false); // empieza la transacción
            try {
                // 1) El vehículo pasa a VENDIDO solo si todavía no lo está. Esta sentencia bloquea la fila,
                //    así dos vendedores no pueden vender el mismo auto al mismo tiempo.
                try (PreparedStatement ps = cx.prepareStatement(
                        "UPDATE vehiculo SET estado = 'VENDIDO' WHERE id = ? AND estado <> 'VENDIDO'")) {
                    ps.setLong(1, venta.vehiculoId());
                    if (ps.executeUpdate() == 0) {
                        throw new ReglaNegocioException("El vehículo ya fue vendido.", "vehiculoId");
                    }
                }
                // 2) Se guarda la venta. Si esta sentencia falla, el rollback deshace el paso 1.
                long id;
                try (PreparedStatement ps = cx.prepareStatement("""
                        INSERT INTO venta (vehiculo_id, usuario_id, comprador_cedula, comprador_nombre, fecha_venta, precio_final)
                        VALUES (?, (SELECT id FROM usuarios WHERE username = ?), ?, ?, ?, ?) RETURNING id""")) {
                    ps.setLong(1, venta.vehiculoId());
                    ps.setString(2, vendedor);
                    ps.setString(3, venta.compradorCedula());
                    ps.setString(4, venta.compradorNombre());
                    ps.setDate(5, Date.valueOf(venta.fechaVenta()));
                    ps.setBigDecimal(6, venta.precioFinal());
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        id = rs.getLong(1);
                    }
                }
                cx.commit(); // los dos cambios quedan guardados juntos
                return id;
            } catch (SQLException | RuntimeException e) {
                cx.rollback(); // no queda ni la venta ni el cambio de estado
                if (e instanceof SQLException sql) {
                    if ("23505".equals(sql.getSQLState())) { // UNIQUE (vehiculo_id): otra venta ganó la carrera
                        throw new ReglaNegocioException("El vehículo ya fue vendido.", "vehiculoId");
                    }
                    throw new IllegalStateException("No se pudo registrar la venta.", sql);
                }
                throw (RuntimeException) e;
            } finally {
                cx.setAutoCommit(autoCommitPrevio);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo conectar con la base de datos.", e);
        }
    }

    private Venta mapear(ResultSet rs, int fila) throws SQLException {
        return new Venta(
                rs.getLong("id"),
                rs.getLong("vehiculo_id"),
                rs.getString("vin"),
                rs.getString("vehiculo"),
                rs.getString("vendedor"),
                rs.getString("comprador_cedula"),
                rs.getString("comprador_nombre"),
                rs.getObject("fecha_venta", LocalDate.class),
                rs.getBigDecimal("precio_final"));
    }
}
