package edu.uio.concesionaria.vehiculo;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.validation.ValidadorBean;
import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import edu.uio.concesionaria.vehiculo.model.EstadoVehiculo;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoServiceImpl;
import edu.uio.concesionaria.vehiculo.service.VehiculoValidator;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class VehiculoServiceImplTest {

    private final MemoriaRepos.Vehiculos repo = new MemoriaRepos.Vehiculos();
    private final VehiculoServiceImpl service = new VehiculoServiceImpl(repo, new VehiculoValidator(
            new ValidadorBean(Validation.buildDefaultValidatorFactory().getValidator()), new MemoriaRepos.Marcas()));

    public static VehiculoDatos datos(String vin, String placa) {
        return new VehiculoDatos(vin, placa, 1L, " Corolla ", 2024, " Gris ", 0, new BigDecimal("24990.00"),
                LocalDate.of(2025, 3, 10), "");
    }

    @Test
    void crudCompletoNormalizaVinYPlaca() {
        Vehiculo v = service.registrar(datos(" jtdxk2deg0d830166 ", "pcd4821"), Origen.CONCESIONARIA);
        assertNotNull(v.id());
        assertEquals("JTDXK2DEG0D830166", v.vin());
        assertEquals("PCD-4821", v.placa());
        assertEquals("Corolla", v.modelo());
        assertEquals("Toyota", v.marca());
        assertEquals(EstadoVehiculo.DISPONIBLE, v.estado());
        assertEquals(Origen.CONCESIONARIA, v.origen());

        VehiculoDatos cambio = new VehiculoDatos("JTDXK2DEG0D830166", "", 2L, "Sportage", 2023, "Rojo", 15000,
                new BigDecimal("31500.50"), LocalDate.of(2025, 3, 10), "RESERVADO");
        Vehiculo a = service.actualizar(v.id(), cambio);
        assertNull(a.placa());
        assertEquals(EstadoVehiculo.RESERVADO, a.estado());
        assertEquals(Origen.CONCESIONARIA, a.origen());

        service.eliminar(v.id());
        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(v.id()));
        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(v.id()));
    }

    @Test
    void erroresVienenPorCampoEnElOrdenDelFormulario() {
        VehiculoDatos malo = new VehiculoDatos("ABC", "12-AB", 1L, "", 1980, "Gris9", -5, new BigDecimal("0"),
                LocalDate.now().plusDays(3), "VENDIDO");
        DatosInvalidosException e = assertThrows(DatosInvalidosException.class,
                () -> service.registrar(malo, Origen.CONCESIONARIA));
        assertEquals(List.of("vin", "placa", "modelo", "anio", "color", "kilometraje", "precio", "fechaIngreso", "estado"),
                List.copyOf(e.getCampos().keySet()));
    }

    @Test
    void rechazaVinConLetrasProhibidasMarcaInexistenteYFechaAntigua() {
        assertThrows(DatosInvalidosException.class,
                () -> service.registrar(datos("JTDXK2DEG0D83016O", null), Origen.CONCESIONARIA));
        VehiculoDatos sinMarca = new VehiculoDatos("JTDXK2DEG0D830166", null, 99L, "X", 2024, "Gris", 0,
                BigDecimal.TEN, LocalDate.of(2025, 1, 1), null);
        DatosInvalidosException e = assertThrows(DatosInvalidosException.class,
                () -> service.registrar(sinMarca, Origen.CONCESIONARIA));
        assertEquals(List.of("marcaId"), List.copyOf(e.getCampos().keySet()));
        VehiculoDatos antiguo = new VehiculoDatos("JTDXK2DEG0D830166", null, 1L, "X", 2024, "Gris", 0,
                BigDecimal.TEN, LocalDate.of(1999, 12, 31), null);
        assertThrows(DatosInvalidosException.class, () -> service.registrar(antiguo, Origen.CONCESIONARIA));
    }

    @Test
    void rechazaDuplicadosYConsultaPorVin() {
        Vehiculo v = service.registrar(datos("JTDXK2DEG0D830166", "PCD-4821"), Origen.IMPORTADORA);
        DatosDuplicadosException vin = assertThrows(DatosDuplicadosException.class,
                () -> service.registrar(datos("jtdxk2deg0d830166", null), Origen.CONCESIONARIA));
        assertEquals("vin", vin.getCampo());
        DatosDuplicadosException placa = assertThrows(DatosDuplicadosException.class,
                () -> service.registrar(datos("KNAJV3KHWMG993518", "PCD4821"), Origen.CONCESIONARIA));
        assertEquals("placa", placa.getCampo());

        assertEquals(v.id(), service.obtenerPorVin(" jtdxk2deg0d830166 ").id());
        assertThrows(DatosInvalidosException.class, () -> service.obtenerPorVin("123"));
        assertThrows(RecursoNoEncontradoException.class, () -> service.obtenerPorVin("KNAJV3KHWMG993518"));
    }

    @Test
    void unVehiculoVendidoSigueVendidoAlEditarlo() {
        Vehiculo v = service.registrar(datos("JTDXK2DEG0D830166", null), Origen.CONCESIONARIA);
        repo.marcarVendido(v.id());
        Vehiculo a = service.actualizar(v.id(), datos("JTDXK2DEG0D830166", null));
        assertEquals(EstadoVehiculo.VENDIDO, a.estado());
    }
}
