package edu.uio.concesionaria.usuario;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.validation.CedulaEcuatorianaValidator;
import edu.uio.concesionaria.usuario.model.RegistroUsuario;
import edu.uio.concesionaria.usuario.model.Usuario;
import edu.uio.concesionaria.usuario.repository.UsuarioRepository;
import edu.uio.concesionaria.usuario.service.Pbkdf2PasswordHasher;
import edu.uio.concesionaria.usuario.service.UsuarioServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioServiceImplTest {

    private final UsuarioServiceImpl service = new UsuarioServiceImpl(
            new MemoriaRepo(), new Pbkdf2PasswordHasher(), new CedulaEcuatorianaValidator());

    @Test
    void registroGuardaHashYPermiteLogin() {
        Usuario u = service.registrar(new RegistroUsuario("  Vendedor.Uno ", "ClaveSegura123", "María Pérez", "0931811087"));
        assertEquals("vendedor.uno", u.username());
        assertEquals("VENDEDOR", u.rol());
        assertNotEquals("ClaveSegura123", u.passwordHash());
        assertTrue(service.autenticar("VENDEDOR.UNO", "ClaveSegura123").isPresent());
        assertTrue(service.autenticar("vendedor.uno", "otra").isEmpty());
        assertEquals("María Pérez", service.consultar("vendedor.uno").nombreCompleto());
    }

    @Test
    void rechazaCedulaInvalidaODuplicadaYDatosMalos() {
        service.registrar(new RegistroUsuario("usuario1", "ClaveSegura123", "Nombre", "1710034065"));
        assertThrows(DatosDuplicadosException.class, () -> service.validarCedulaDisponible("1710034065"));
        assertThrows(DatosInvalidosException.class, () -> service.validarCedulaDisponible("0102030405"));
        assertThrows(DatosDuplicadosException.class,
                () -> service.registrar(new RegistroUsuario("USUARIO1", "ClaveSegura123", "Otro", "1713175071")));
        assertThrows(DatosInvalidosException.class,
                () -> service.registrar(new RegistroUsuario("u", "123", "Otro", "1713175071")));
    }

    static class MemoriaRepo implements UsuarioRepository {
        private final Map<String, Usuario> datos = new HashMap<>();
        public Optional<Usuario> findByUsername(String u) { return Optional.ofNullable(datos.get(u)); }
        public boolean existsByUsername(String u) { return datos.containsKey(u); }
        public boolean existsByCedula(String c) { return datos.values().stream().anyMatch(u -> c.equals(u.cedula())); }
        public Usuario insert(Usuario u) { datos.put(u.username(), u); return u; }
        public boolean actualizarClave(String u, String h) {
            Usuario x = datos.get(u);
            if (x == null) return false;
            datos.put(u, new Usuario(x.username(), h, x.nombreCompleto(), x.rol(), x.cedula()));
            return true;
        }
    }
}
