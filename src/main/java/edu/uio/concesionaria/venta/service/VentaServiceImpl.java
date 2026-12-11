package edu.uio.concesionaria.venta.service;

import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.exception.ReglaNegocioException;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.shared.validation.IdentificacionValidator;
import edu.uio.concesionaria.shared.validation.ValidadorBean;
import edu.uio.concesionaria.vehiculo.model.EstadoVehiculo;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoConsultaService;
import edu.uio.concesionaria.venta.dto.VentaDatos;
import edu.uio.concesionaria.venta.model.Venta;
import edu.uio.concesionaria.venta.repository.VentaRepository;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Reglas de la venta. La parte atómica (cambiar el estado del vehículo y guardar la venta) la
 * hace JdbcVentaRepository en una transacción manual, por eso este método no usa @Transactional.
 */
@Service
public class VentaServiceImpl implements VentaService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final VentaRepository repository;
    private final VehiculoConsultaService vehiculos;
    private final ValidadorBean validadorBean;
    private final IdentificacionValidator cedulas;

    public VentaServiceImpl(VentaRepository repository, VehiculoConsultaService vehiculos,
                            ValidadorBean validadorBean, IdentificacionValidator cedulas) {
        this.repository = repository;
        this.vehiculos = vehiculos;
        this.validadorBean = validadorBean;
        this.cedulas = cedulas;
    }

    @Override
    public Pagina<Venta> listar(int pagina, int tamano) {
        return repository.listar(Math.max(pagina, 0), Math.clamp(tamano, 1, 100));
    }

    @Override
    public Venta obtener(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una venta con id " + id + "."));
    }

    @Override
    public Venta registrar(VentaDatos datos, String vendedor) {
        validadorBean.validar(datos, "de la venta");
        Vehiculo vehiculo = vehiculos.obtener(datos.vehiculoId());
        if (vehiculo.estado() == EstadoVehiculo.VENDIDO) {
            throw new ReglaNegocioException("El vehículo ya fue vendido.", "vehiculoId");
        }
        if (datos.fechaVenta().isBefore(vehiculo.fechaIngreso())) {
            String m = "La fecha de venta no puede ser anterior al ingreso del vehículo ("
                    + vehiculo.fechaIngreso().format(FECHA) + ").";
            throw new DatosInvalidosException(m, Map.of("fechaVenta", m));
        }
        Venta nueva = new Venta(null, vehiculo.id(), vehiculo.vin(), null, vendedor,
                cedulas.normalizar(datos.compradorCedula()), datos.compradorNombre().trim(),
                datos.fechaVenta(), datos.precioFinal());
        return obtener(repository.registrar(nueva, vendedor));
    }
}
