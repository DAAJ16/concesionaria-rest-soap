package edu.uio.concesionaria.vehiculo.service;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import edu.uio.concesionaria.vehiculo.model.EstadoVehiculo;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.repository.VehiculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Única capa de negocio de vehículos: la usan el controlador REST, el endpoint SOAP y (para las
 * reglas) la carga CSV. No sabe nada de HTTP, JSON ni XML.
 *
 * Concurrencia: cada escritura corre en una transacción y las restricciones UNIQUE de PostgreSQL
 * deciden si dos peticiones llegan a la vez con el mismo VIN o placa.
 */
@Service
public class VehiculoServiceImpl implements VehiculoConsultaService, VehiculoGestionService {

    private final VehiculoRepository repository;
    private final VehiculoValidator validator;

    public VehiculoServiceImpl(VehiculoRepository repository, VehiculoValidator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Vehiculo> listar() {
        return repository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<Vehiculo> buscar(FiltroVehiculos f) {
        String estado = f.estado() == null ? null : f.estado().trim().toUpperCase(Locale.ROOT);
        if (estado != null && !estado.isEmpty() && !List.of("DISPONIBLE", "RESERVADO", "VENDIDO").contains(estado)) {
            throw new DatosInvalidosException("El estado debe ser DISPONIBLE, RESERVADO o VENDIDO.");
        }
        return repository.buscar(new FiltroVehiculos(f.buscar(), f.marcaId(), estado,
                Math.max(f.pagina(), 0), Math.clamp(f.tamano(), 1, 100)));
    }

    @Override
    @Transactional(readOnly = true)
    public Vehiculo obtener(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un vehículo con id " + id + "."));
    }

    @Override
    @Transactional(readOnly = true)
    public Vehiculo obtenerPorVin(String vin) {
        String limpio = vin == null ? "" : vin.trim().toUpperCase(Locale.ROOT);
        if (!limpio.matches("[A-HJ-NPR-Z0-9]{17}")) {
            String m = "El VIN debe tener 17 caracteres: letras y números, sin I, O ni Q.";
            throw new DatosInvalidosException(m, Map.of("vin", m));
        }
        return repository.findByVin(limpio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un vehículo con el VIN " + limpio + "."));
    }

    @Override
    @Transactional
    public Vehiculo registrar(VehiculoDatos datos, Origen origen) {
        VehiculoDatos v = validator.validar(datos);
        verificarUnicos(v, null);
        long id = repository.insert(armar(null, v, EstadoVehiculo.valueOf(v.estado()),
                origen == null ? Origen.CONCESIONARIA : origen));
        return obtener(id);
    }

    @Override
    @Transactional
    public Vehiculo actualizar(long id, VehiculoDatos datos) {
        VehiculoDatos v = validator.validar(datos);
        Vehiculo actual = obtener(id);
        verificarUnicos(v, id);
        // Un vehículo vendido sigue vendido: el estado VENDIDO solo cambia con la venta.
        EstadoVehiculo estado = actual.estado() == EstadoVehiculo.VENDIDO
                ? EstadoVehiculo.VENDIDO : EstadoVehiculo.valueOf(v.estado());
        if (!repository.update(armar(id, v, estado, actual.origen()))) {
            throw new RecursoNoEncontradoException("No existe un vehículo con id " + id + ".");
        }
        return obtener(id);
    }

    @Override
    @Transactional
    public void eliminar(long id) {
        if (!repository.deleteById(id)) {
            throw new RecursoNoEncontradoException("No existe un vehículo con id " + id + ".");
        }
    }

    // Comprobación previa para un mensaje claro; la base sigue siendo la garantía final (UNIQUE).
    private void verificarUnicos(VehiculoDatos v, Long excluirId) {
        String otro = excluirId == null ? "un" : "otro";
        if (repository.existsByVin(v.vin(), excluirId)) {
            throw new DatosDuplicadosException("Ya existe " + otro + " vehículo con ese VIN.", "vin");
        }
        if (repository.existsByPlaca(v.placa(), excluirId)) {
            throw new DatosDuplicadosException("Ya existe " + otro + " vehículo con esa placa.", "placa");
        }
    }

    private static Vehiculo armar(Long id, VehiculoDatos v, EstadoVehiculo estado, Origen origen) {
        return new Vehiculo(id, v.vin(), v.placa(), v.marcaId(), null, v.modelo(), v.anio(), v.color(),
                v.kilometraje(), v.precio(), v.fechaIngreso(), estado, origen);
    }
}
