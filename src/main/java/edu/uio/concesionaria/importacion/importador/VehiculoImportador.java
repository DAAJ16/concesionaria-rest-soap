package edu.uio.concesionaria.importacion.importador;

import edu.uio.concesionaria.importacion.model.TablaImportable;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.validation.Conversion;
import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import edu.uio.concesionaria.vehiculo.model.EstadoVehiculo;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoValidator;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Importación de la tabla vehiculo. Cada fila pasa por el mismo VehiculoValidator que usan
 * REST y SOAP (VIN, placa, año, kilometraje, precio, fecha), así que un vehículo cargado por
 * CSV cumple exactamente las mismas reglas. La marca se escribe por su nombre y se busca en
 * el catálogo cargado en memoria al empezar (no una consulta por fila).
 */
@Component
public class VehiculoImportador implements ImportadorTabla<Vehiculo> {

    private static final TablaImportable DEFINICION = new TablaImportable(
            "vehiculo",
            "Vehículos del inventario: VIN, placa, marca (por nombre), modelo, año, color, kilometraje, precio y fecha de ingreso.",
            List.of("vin", "placa", "marca", "modelo", "anio", "color", "kilometraje", "precio", "fecha_ingreso", "estado"),
            List.of("placa", "estado"),
            List.of("id"));

    private final VehiculoValidator validator;
    /** nombre de la marca en minúsculas → id. Las importaciones corren de una en una (un solo hilo). */
    private final Map<String, Long> marcas = new HashMap<>();

    public VehiculoImportador(VehiculoValidator validator) {
        this.validator = validator;
    }

    @Override
    public TablaImportable definicion() {
        return DEFINICION;
    }

    @Override
    public void cargarClavesExistentes(Connection conexion, ClavesRegistradas claves) throws SQLException {
        Map<String, Long> catalogo = new HashMap<>();
        try (PreparedStatement ps = conexion.prepareStatement("SELECT nombre, id FROM marca");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                catalogo.put(rs.getString(1), rs.getLong(2));
            }
        }
        usarCatalogo(catalogo);
        try (PreparedStatement ps = conexion.prepareStatement("SELECT vin, placa FROM vehiculo");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                claves.agregarExistente("vin", rs.getString(1));
                if (rs.getString(2) != null) {
                    claves.agregarExistente("placa", rs.getString(2));
                }
            }
        }
    }

    /** Reemplaza el catálogo de marcas (nombre → id) con el que se resuelven las filas. */
    public void usarCatalogo(Map<String, Long> catalogo) {
        marcas.clear();
        catalogo.forEach((nombre, id) -> marcas.put(nombre.toLowerCase(Locale.ROOT), id));
    }

    @Override
    public Vehiculo validar(Map<String, String> valores) {
        String marca = Campos.obligatorio(valores, "marca", 40);
        Long marcaId = marcas.get(marca.toLowerCase(Locale.ROOT));
        if (marcaId == null) {
            throw new DatoInvalidoException("La marca \"" + marca + "\" no está en el catálogo.");
        }
        try {
            VehiculoDatos d = validator.validarFormato(new VehiculoDatos(
                    valores.get("vin"),
                    valores.get("placa"),
                    marcaId,
                    valores.get("modelo"),
                    Conversion.entero(valores.get("anio"), "anio", "El año"),
                    valores.get("color"),
                    Conversion.entero(valores.get("kilometraje"), "kilometraje", "El kilometraje"),
                    Conversion.decimal(valores.get("precio"), "precio", "El precio"),
                    Conversion.fecha(valores.get("fecha_ingreso"), "fechaIngreso", "La fecha de ingreso"),
                    valores.get("estado")));
            return new Vehiculo(null, d.vin(), d.placa(), marcaId, marca, d.modelo(), d.anio(), d.color(),
                    d.kilometraje(), d.precio(), d.fechaIngreso(), EstadoVehiculo.valueOf(d.estado()), Origen.CARGA_CSV);
        } catch (DatosInvalidosException e) {
            throw new DatoInvalidoException(e.getMessage());
        }
    }

    @Override
    public List<ClaveUnica> clavesUnicas(Vehiculo fila) {
        return fila.placa() == null
                ? List.of(new ClaveUnica("vin", "el VIN", fila.vin()))
                : List.of(new ClaveUnica("vin", "el VIN", fila.vin()), new ClaveUnica("placa", "la placa", fila.placa()));
    }

    @Override
    public String sqlInsercion() {
        return "INSERT INTO vehiculo (vin, placa, marca_id, modelo, anio, color, kilometraje, precio, fecha_ingreso, estado, origen) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'CARGA_CSV') ON CONFLICT DO NOTHING";
    }

    @Override
    public void asignar(PreparedStatement ps, Vehiculo v) throws SQLException {
        ps.setString(1, v.vin());
        ps.setString(2, v.placa());
        ps.setLong(3, v.marcaId());
        ps.setString(4, v.modelo());
        ps.setInt(5, v.anio());
        ps.setString(6, v.color());
        ps.setInt(7, v.kilometraje());
        ps.setBigDecimal(8, v.precio());
        ps.setDate(9, Date.valueOf(v.fechaIngreso()));
        ps.setString(10, v.estado().name());
    }
}
