package edu.uio.concesionaria.usuario;

import edu.uio.concesionaria.usuario.service.BcryptPasswordHasher;
import edu.uio.concesionaria.usuario.service.Pbkdf2PasswordHasher;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class BcryptPasswordHasherTest {

    private final BcryptPasswordHasher hasher = new BcryptPasswordHasher();

    /** La sal son los 22 caracteres que siguen a "$2a$10$". */
    static String sal(String hash) {
        return hash.substring(7, 29);
    }

    @Test
    void laMismaClaveDaHashesConSalDistintaYAmbosVerifican() {
        String h1 = hasher.hash("Concesionaria2026");
        String h2 = hasher.hash("Concesionaria2026");
        assertTrue(h1.startsWith("$2a$10$"), h1);
        assertEquals(60, h1.length());
        assertNotEquals(h1, h2);
        assertNotEquals(sal(h1), sal(h2));
        assertFalse(h1.contains("Concesionaria2026"));
        assertTrue(hasher.matches("Concesionaria2026", h1));
        assertTrue(hasher.matches("Concesionaria2026", h2));
        assertFalse(hasher.matches("concesionaria2026", h1));
        assertFalse(hasher.matches(null, h1));
        assertFalse(hasher.matches("Concesionaria2026", null));
        assertFalse(hasher.necesitaActualizarse(h1));
    }

    @Test
    void aceptaHashesAnterioresYPideActualizarlos() {
        String pbkdf2 = new Pbkdf2PasswordHasher().hash("ClaveVieja123");
        assertTrue(hasher.matches("ClaveVieja123", pbkdf2));
        assertFalse(hasher.matches("otra", pbkdf2));
        assertTrue(hasher.necesitaActualizarse(pbkdf2));
        // Un BCrypt con coste menor también se sube a coste 10 en el siguiente login.
        String costeBajo = new BCryptPasswordEncoder(4).encode("ClaveVieja123");
        assertTrue(hasher.matches("ClaveVieja123", costeBajo));
        assertTrue(hasher.necesitaActualizarse(costeBajo));
    }

    @Test
    void noVerificaHashesConCosteExcesivo() {
        String h = hasher.hash("Concesionaria2026");
        // Mismo hash con coste 31: verificarlo tardaría días, así que se rechaza sin calcular.
        String coste31 = "$2a$31$" + h.substring(7);
        long inicio = System.nanoTime();
        assertFalse(hasher.matches("Concesionaria2026", coste31));
        assertTrue(System.nanoTime() - inicio < 1_000_000_000L, "debe rechazarse al instante");
        assertFalse(BcryptPasswordHasher.costeAceptable(coste31));
        assertFalse(BcryptPasswordHasher.costeAceptable("$2a$13$" + h.substring(7)));
        assertTrue(BcryptPasswordHasher.costeAceptable("$2a$12$" + h.substring(7)));
        assertTrue(BcryptPasswordHasher.costeAceptable(h));
    }

    @Test
    void rechazaClavesDeMasDe72Bytes() {
        String larga = "ñ".repeat(37); // 74 bytes en UTF-8
        assertFalse(BcryptPasswordHasher.longitudValida(larga));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(larga));
        assertFalse(hasher.matches(larga, hasher.hash("Concesionaria2026")));
        assertTrue(BcryptPasswordHasher.longitudValida("a".repeat(72)));
    }
}
