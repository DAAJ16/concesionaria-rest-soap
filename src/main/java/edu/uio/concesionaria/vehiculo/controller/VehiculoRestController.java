package edu.uio.concesionaria.vehiculo.controller;

import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import edu.uio.concesionaria.vehiculo.dto.VehiculoResponse;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoConsultaService;
import edu.uio.concesionaria.vehiculo.service.VehiculoGestionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST delgado: valida la entrada con @Valid, llama al servicio y arma la respuesta.
 * Requiere JWT (JwtInterceptor).
 *
 * GET    /api/v1/vehiculos?buscar=&marca=&estado=&pagina=&tamano=  -> 200 + X-Total-Count
 * GET    /api/v1/vehiculos/{id}  -> 200 / 404
 * POST   /api/v1/vehiculos       -> 201 + Location / 400 / 409
 * PUT    /api/v1/vehiculos/{id}  -> 200 / 400 / 404 / 409
 * DELETE /api/v1/vehiculos/{id}  -> 204 / 404 / 409 (tiene una venta)
 */
@RestController
@RequestMapping("/api/v1/vehiculos")
public class VehiculoRestController {

    private final VehiculoConsultaService consultaService;
    private final VehiculoGestionService gestionService;

    public VehiculoRestController(VehiculoConsultaService consultaService, VehiculoGestionService gestionService) {
        this.consultaService = consultaService;
        this.gestionService = gestionService;
    }

    @GetMapping
    public ResponseEntity<List<VehiculoResponse>> listar(@RequestParam(required = false) String buscar,
                                                         @RequestParam(required = false) Long marca,
                                                         @RequestParam(required = false) String estado,
                                                         @RequestParam(defaultValue = "0") int pagina,
                                                         @RequestParam(defaultValue = "20") int tamano) {
        Pagina<Vehiculo> r = consultaService.buscar(new FiltroVehiculos(buscar, marca, estado, pagina, tamano));
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(r.total()))
                .body(r.elementos().stream().map(VehiculoResponse::de).toList());
    }

    @GetMapping("/{id}")
    public VehiculoResponse obtener(@PathVariable long id) {
        return VehiculoResponse.de(consultaService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<VehiculoResponse> crear(@Valid @RequestBody VehiculoDatos datos) {
        Vehiculo creado = gestionService.registrar(datos, Origen.CONCESIONARIA);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(VehiculoResponse.de(creado));
    }

    @PutMapping("/{id}")
    public VehiculoResponse actualizar(@PathVariable long id, @Valid @RequestBody VehiculoDatos datos) {
        return VehiculoResponse.de(gestionService.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable long id) {
        gestionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
