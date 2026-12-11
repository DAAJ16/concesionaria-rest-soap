package edu.uio.concesionaria.marca.service;

import edu.uio.concesionaria.marca.model.Marca;
import edu.uio.concesionaria.marca.repository.MarcaRepository;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class MarcaServiceImpl implements MarcaService {

    private final MarcaRepository repository;

    public MarcaServiceImpl(MarcaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Marca> listar() {
        return repository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public long idPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("La marca es obligatoria.", Map.of("marca", "La marca es obligatoria."));
        }
        return repository.findByNombre(nombre).map(Marca::id).orElseThrow(() -> {
            String m = "La marca \"" + nombre.trim() + "\" no está en el catálogo.";
            return new DatosInvalidosException(m, Map.of("marca", m));
        });
    }
}
