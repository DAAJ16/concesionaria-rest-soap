package edu.uio.concesionaria.seguridad;

import edu.uio.concesionaria.usuario.dto.UsuarioSesion;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenServiceTest {

    private static final String SECRETO = "una-clave-de-prueba-de-al-menos-32-caracteres";
    private static final UsuarioSesion ANA = new UsuarioSesion("ana", "Ana Pérez", "VENDEDOR");

    @Test
    void elTokenEmitidoSeVerificaYDevuelveElUsuario() {
        JwtTokenService jwt = new JwtTokenService(SECRETO, 8);
        String token = jwt.emitir(ANA);
        assertEquals(3, token.split("\\.").length);
        assertEquals(ANA, jwt.verificar(token).orElseThrow());
    }

    @Test
    void rechazaTokenAlteradoFirmadoConOtraClaveOVencido() {
        JwtTokenService jwt = new JwtTokenService(SECRETO, 8);
        String token = jwt.emitir(ANA);
        String[] p = token.split("\\.");
        String otroPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin\",\"rol\":\"ADMIN\",\"exp\":9999999999}".getBytes());
        assertTrue(jwt.verificar(p[0] + "." + otroPayload + "." + p[2]).isEmpty());
        assertTrue(new JwtTokenService(SECRETO + "x", 8).verificar(token).isEmpty());
        assertTrue(jwt.verificar("no-es-un-token").isEmpty());

        Clock ayer = Clock.fixed(Instant.now().minus(Duration.ofDays(1)), ZoneOffset.UTC);
        String vencido = new JwtTokenService(SECRETO, Duration.ofHours(8), ayer).emitir(ANA);
        assertTrue(jwt.verificar(vencido).isEmpty());
    }

    @Test
    void unTokenRevocadoAlCerrarSesionDejaDeValer() {
        JwtTokenService jwt = new JwtTokenService(SECRETO, 8);
        String cerrado = jwt.emitir(ANA);
        String otro = jwt.emitir(ANA);
        assertNotEquals(cerrado, otro, "cada token lleva su propio jti");
        jwt.revocar(cerrado);
        assertTrue(jwt.verificar(cerrado).isEmpty());
        assertEquals(ANA, jwt.verificar(otro).orElseThrow());
        jwt.revocar("no-es-un-token");
    }

    @Test
    void exigeUnaClaveLarga() {
        assertThrows(IllegalStateException.class, () -> new JwtTokenService("corta", 8));
    }
}
