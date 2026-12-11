package edu.uio.concesionaria.marca.controller;

import edu.uio.concesionaria.marca.model.Marca;
import edu.uio.concesionaria.marca.service.MarcaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** GET /api/v1/marcas: catálogo para el select del formulario y el filtro del inventario. */
@RestController
@RequestMapping("/api/v1/marcas")
public class MarcaRestController {

    private final MarcaService service;

    public MarcaRestController(MarcaService service) {
        this.service = service;
    }

    @GetMapping
    public List<Marca> listar() {
        return service.listar();
    }
}
