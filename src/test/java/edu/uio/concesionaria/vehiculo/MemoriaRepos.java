package edu.uio.concesionaria.vehiculo;

import edu.uio.concesionaria.marca.model.Marca;
import edu.uio.concesionaria.marca.repository.MarcaRepository;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.repository.VehiculoRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Repositorios en memoria que respetan el contrato (incluida la unicidad) para las pruebas. */
public final class MemoriaRepos {

    private MemoriaRepos() {
    }

    public static class Marcas implements MarcaRepository {
        private final List<Marca> datos = List.of(new Marca(1, "Toyota", "Japón"), new Marca(2, "Kia", "Corea del Sur"));

        public List<Marca> findAll() { return datos; }
        public boolean existsById(long id) { return datos.stream().anyMatch(m -> m.id() == id); }
        public Optional<Marca> findByNombre(String n) {
            return datos.stream().filter(m -> m.nombre().equalsIgnoreCase(n.trim())).findFirst();
        }
    }

    public static class Vehiculos implements VehiculoRepository {
        private final Map<Long, Vehiculo> datos = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong(1);

        public List<Vehiculo> findAll() { return new ArrayList<>(datos.values()); }
        public Pagina<Vehiculo> buscar(FiltroVehiculos f) { return new Pagina<>(findAll(), datos.size()); }
        public Optional<Vehiculo> findById(long id) { return Optional.ofNullable(datos.get(id)); }
        public Optional<Vehiculo> findByVin(String vin) {
            return datos.values().stream().filter(v -> v.vin().equals(vin)).findFirst();
        }
        public boolean existsByVin(String vin, Long ex) {
            return datos.values().stream().anyMatch(v -> v.vin().equals(vin) && !v.id().equals(ex));
        }
        public boolean existsByPlaca(String placa, Long ex) {
            return placa != null && datos.values().stream().anyMatch(v -> placa.equals(v.placa()) && !v.id().equals(ex));
        }
        public long insert(Vehiculo v) { long id = seq.getAndIncrement(); datos.put(id, conId(id, v)); return id; }
        public boolean update(Vehiculo v) { return datos.replace(v.id(), conId(v.id(), v)) != null; }
        public boolean deleteById(long id) { return datos.remove(id) != null; }

        /** Simula la venta (en la base lo hace JdbcVentaRepository dentro de su transacción). */
        public void marcarVendido(long id) {
            Vehiculo v = Objects.requireNonNull(datos.get(id));
            datos.put(id, new Vehiculo(id, v.vin(), v.placa(), v.marcaId(), v.marca(), v.modelo(), v.anio(), v.color(),
                    v.kilometraje(), v.precio(), v.fechaIngreso(), edu.uio.concesionaria.vehiculo.model.EstadoVehiculo.VENDIDO,
                    v.origen()));
        }

        private static Vehiculo conId(long id, Vehiculo v) {
            String marca = v.marcaId() == 1 ? "Toyota" : "Kia";
            return new Vehiculo(id, v.vin(), v.placa(), v.marcaId(), marca, v.modelo(), v.anio(), v.color(),
                    v.kilometraje(), v.precio(), v.fechaIngreso(), v.estado(), v.origen());
        }
    }
}
