package edu.uio.concesionaria.usuario.service;

import edu.uio.concesionaria.usuario.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, fija la contraseña del usuario "admin" con la variable de entorno ADMIN_PASSWORD.
 * Así la clave del administrador nunca está en bd.sql, en el código ni en Git.
 */
@Component
public class AdministradorInicial implements ApplicationRunner {

    public static final String USUARIO_ADMIN = "admin";
    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

    private final UsuarioRepository repository;
    private final PasswordHasher hasher;
    private final String clave;

    public AdministradorInicial(UsuarioRepository repository, PasswordHasher hasher,
                                @Value("${concesionaria.admin.password}") String clave) {
        if (clave == null || clave.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD debe tener 8 caracteres o más.");
        }
        if (!BcryptPasswordHasher.longitudValida(clave)) {
            throw new IllegalStateException("ADMIN_PASSWORD no debe superar " + BcryptPasswordHasher.MAX_BYTES + " bytes (límite de BCrypt).");
        }
        this.repository = repository;
        this.hasher = hasher;
        this.clave = clave;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Solo se reescribe si cambió o si el hash es del formato anterior (PBKDF2),
        // para no generar un hash nuevo en cada arranque.
        boolean vigente = repository.findByUsername(USUARIO_ADMIN)
                .map(u -> hasher.matches(clave, u.passwordHash()) && !hasher.necesitaActualizarse(u.passwordHash()))
                .orElse(true);
        if (!vigente && repository.actualizarClave(USUARIO_ADMIN, hasher.hash(clave))) {
            log.info("Contraseña del usuario admin tomada de ADMIN_PASSWORD.");
        }
    }
}
