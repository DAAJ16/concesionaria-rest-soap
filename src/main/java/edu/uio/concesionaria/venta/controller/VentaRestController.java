package edu.uio.concesionaria.venta.controller;

import edu.uio.concesionaria.seguridad.JwtInterceptor;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.usuario.dto.UsuarioSesion;
import edu.uio.concesionaria.venta.dto.VentaDatos;
import edu.uio.concesionaria.venta.dto.VentaResponse;
import edu.uio.concesionaria.venta.model.Venta;
import edu.uio.concesionaria.venta.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * GET  /api/v1/ventas?pagina=&tamano=  -> 200 + X-Total-Count
 * GET  /api/v1/ventas/{id}            -> 200 / 404
 * POST /api/v1/ventas                 -> 201 + Location / 400 / 404 / 409 (ya vendido)
 */
@RestController
@RequestMapping("/api/v1/ventas")
public class VentaRestController {

    private final VentaService service;

    public VentaRestController(VentaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<VentaResponse>> listar(@RequestParam(defaultValue = "0") int pagina,
                                                      @RequestParam(defaultValue = "20") int tamano) {
        Pagina<Venta> r = service.listar(pagina, tamano);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(r.total()))
                .body(r.elementos().stream().map(VentaResponse::de).toList());
    }

    @GetMapping("/{id}")
    public VentaResponse obtener(@PathVariable long id) {
        return VentaResponse.de(service.obtener(id));
    }

    @PostMapping
    public ResponseEntity<VentaResponse> registrar(@Valid @RequestBody VentaDatos datos,
                                                   @RequestAttribute(JwtInterceptor.USUARIO) UsuarioSesion usuario) {
        Venta venta = service.registrar(datos, usuario.username());
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(venta.id()).toUri();
        return ResponseEntity.created(ubicacion).body(VentaResponse.de(venta));
    }
}
