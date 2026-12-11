package edu.uio.concesionaria.venta;

import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.exception.ReglaNegocioException;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.shared.validation.CedulaEcuatorianaValidator;
import edu.uio.concesionaria.shared.validation.ValidadorBean;
import edu.uio.concesionaria.vehiculo.MemoriaRepos;
import edu.uio.concesionaria.vehiculo.model.EstadoVehiculo;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoServiceImpl;
import edu.uio.concesionaria.vehiculo.service.VehiculoValidator;
import edu.uio.concesionaria.venta.dto.VentaDatos;
import edu.uio.concesionaria.venta.model.Venta;
import edu.uio.concesionaria.venta.repository.VentaRepository;
import edu.uio.concesionaria.venta.service.VentaServiceImpl;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static edu.uio.concesionaria.vehiculo.VehiculoServiceImplTest.datos;
import static org.junit.jupiter.api.Assertions.*;

class VentaServiceImplTest {

    private final ValidadorBean bean = new ValidadorBean(Validation.buildDefaultValidatorFactory().getValidator());
    private final MemoriaRepos.Vehiculos vehiculosRepo = new MemoriaRepos.Vehiculos();
    private final VehiculoServiceImpl vehiculos = new VehiculoServiceImpl(vehiculosRepo,
            new VehiculoValidator(bean, new MemoriaRepos.Marcas()));
    private final MemoriaVentas ventas = new MemoriaVentas();
    private final VentaServiceImpl service = new VentaServiceImpl(ventas, vehiculos, bean, new CedulaEcuatorianaValidator());

    @Test
    void registraLaVentaYElVehiculoQuedaVendido() {
        Vehiculo v = vehiculos.registrar(datos("JTDXK2DEG0D830166", null), Origen.CONCESIONARIA);
        Venta venta = service.registrar(new VentaDatos(v.id(), " 1710034065 ", " Ana Torres ",
                LocalDate.of(2025, 4, 2), new BigDecimal("23990.00")), "carla.mena");
        assertEquals("1710034065", venta.compradorCedula());
        assertEquals("Ana Torres", venta.compradorNombre());
        assertEquals("carla.mena", venta.vendedor());
        assertEquals(EstadoVehiculo.VENDIDO, vehiculos.obtener(v.id()).estado());

        ReglaNegocioException otra = assertThrows(ReglaNegocioException.class, () -> service.registrar(
                new VentaDatos(v.id(), "0905551230", "Luis Mora", LocalDate.of(2025, 4, 3), BigDecimal.TEN), "luis.vera"));
        assertEquals("vehiculoId", otra.getCampo());
    }

    @Test
    void validaCedulaFechaYPrecio() {
        Vehiculo v = vehiculos.registrar(datos("JTDXK2DEG0D830166", null), Origen.CONCESIONARIA);
        DatosInvalidosException e = assertThrows(DatosInvalidosException.class, () -> service.registrar(
                new VentaDatos(v.id(), "1710034066", "Ana3", LocalDate.now().plusDays(1), new BigDecimal("-1")), "carla.mena"));
        assertEquals(List.of("compradorCedula", "compradorNombre", "fechaVenta", "precioFinal"),
                List.copyOf(e.getCampos().keySet()));

        DatosInvalidosException antes = assertThrows(DatosInvalidosException.class, () -> service.registrar(
                new VentaDatos(v.id(), "1710034065", "Ana", LocalDate.of(2025, 3, 9), BigDecimal.TEN), "carla.mena"));
        assertEquals(List.of("fechaVenta"), List.copyOf(antes.getCampos().keySet()));
        assertEquals(EstadoVehiculo.DISPONIBLE, vehiculos.obtener(v.id()).estado());

        assertThrows(RecursoNoEncontradoException.class, () -> service.registrar(
                new VentaDatos(99L, "1710034065", "Ana", LocalDate.of(2025, 4, 1), BigDecimal.TEN), "carla.mena"));
    }

    /** Ventas en memoria: registrar hace los dos cambios juntos, como la transacción JDBC. */
    class MemoriaVentas implements VentaRepository {
        private final List<Venta> datos = new ArrayList<>();

        public Pagina<Venta> listar(int pagina, int tamano) { return new Pagina<>(datos, datos.size()); }
        public Optional<Venta> findById(long id) { return datos.stream().filter(v -> v.id() == id).findFirst(); }
        public long registrar(Venta v, String vendedor) {
            vehiculosRepo.marcarVendido(v.vehiculoId());
            long id = datos.size() + 1L;
            datos.add(new Venta(id, v.vehiculoId(), v.vin(), "Toyota Corolla 2024", vendedor, v.compradorCedula(),
                    v.compradorNombre(), v.fechaVenta(), v.precioFinal()));
            return id;
        }
    }
}
