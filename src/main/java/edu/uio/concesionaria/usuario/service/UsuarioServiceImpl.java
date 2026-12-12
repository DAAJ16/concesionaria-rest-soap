package edu.uio.concesionaria.usuario.service;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.validation.IdentificacionValidator;
import edu.uio.concesionaria.usuario.model.RegistroUsuario;
import edu.uio.concesionaria.usuario.model.Usuario;
import edu.uio.concesionaria.usuario.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

/** Única capa de negocio de usuarios, compartida por REST y SOAP. */
@Service
public class UsuarioServiceImpl implements AutenticacionService, RegistroUsuarioService {

    public static final String ROL_POR_DEFECTO = "VENDEDOR";
    /** Mismo catálogo que la restricción CHECK ck_usuarios_rol de bd.sql. */
    public static final java.util.List<String> ROLES = java.util.List.of("VENDEDOR", "JEFE_VENTAS", "ADMIN");

    private final UsuarioRepository repository;
    private final PasswordHasher passwordHasher;
    private final IdentificacionValidator identificacionValidator;

    public UsuarioServiceImpl(UsuarioRepository repository, PasswordHasher passwordHasher,
                              IdentificacionValidator identificacionValidator) {
        this.repository = repository;
        this.passwordHasher = passwordHasher;
        this.identificacionValidator = identificacionValidator;
    }

    /**
     * Compara la clave con el hash guardado (BCrypt verifica usando la sal que lleva el propio hash).
     * Si el hash era del formato anterior (PBKDF2) o de un coste menor, se reemplaza por uno BCrypt
     * nuevo aprovechando que en este momento se conoce la clave correcta.
     */
    @Override
    @Transactional
    public Optional<Usuario> autenticar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            return Optional.empty();
        }
        Optional<Usuario> usuario = repository.findByUsername(normalizar(username))
                .filter(u -> passwordHasher.matches(password, u.passwordHash()));
        usuario.filter(u -> passwordHasher.necesitaActualizarse(u.passwordHash()))
                .ifPresent(u -> repository.actualizarClave(u.username(), passwordHasher.hash(password)));
        return usuario;
    }

    @Override
    @Transactional(readOnly = true)
    public String validarCedulaDisponible(String cedula) {
        identificacionValidator.motivoInvalidez(cedula).ifPresent(m -> {
            throw new DatosInvalidosException(m);
        });
        String limpia = identificacionValidator.normalizar(cedula);
        if (repository.existsByCedula(limpia)) {
            throw new DatosDuplicadosException("Ya existe una cuenta registrada con esa cédula.");
        }
        return limpia;
    }

    @Override
    @Transactional
    public Usuario registrar(RegistroUsuario datos) {
        if (datos == null) {
            throw new DatosInvalidosException("Cédula, nombre, usuario y clave son obligatorios");
        }
        // 1) La cédula se valida antes que todo lo demás.
        String cedula = validarCedulaDisponible(datos.cedula());
        String username = normalizar(datos.username());
        String nombre = datos.nombre() == null ? "" : datos.nombre().trim();
        if (!username.matches("[a-z0-9._-]{3,50}")) {
            throw new DatosInvalidosException(
                    "El usuario debe tener entre 3 y 50 caracteres: letras, números, punto, guion o guion bajo.");
        }
        if (datos.password() == null || datos.password().length() < 8) {
            throw new DatosInvalidosException("La contraseña debe tener al menos 8 caracteres.");
        }
        if (!BcryptPasswordHasher.longitudValida(datos.password())) {
            throw new DatosInvalidosException("La contraseña es demasiado larga (máximo "
                    + BcryptPasswordHasher.MAX_BYTES + " bytes; las tildes y la ñ ocupan 2).");
        }
        if (nombre.isBlank() || nombre.length() > 120) {
            throw new DatosInvalidosException("El nombre es obligatorio y no debe superar 120 caracteres.");
        }
        if (repository.existsByUsername(username)) {
            throw new DatosDuplicadosException("Ese nombre de usuario ya está registrado.");
        }
        return repository.insert(new Usuario(username, passwordHasher.hash(datos.password()),
                nombre, ROL_POR_DEFECTO, cedula));
    }

    @Override
    @Transactional(readOnly = true)
    public Usuario consultar(String username) {
        return repository.findByUsername(normalizar(username))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + username));
    }

    private String normalizar(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
