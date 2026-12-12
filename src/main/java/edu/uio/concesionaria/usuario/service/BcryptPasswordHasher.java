package edu.uio.concesionaria.usuario.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Hash de contraseñas con BCrypt (spring-security-crypto).
 *
 * BCrypt genera por sí mismo una sal aleatoria de 16 bytes en cada {@link #hash} y la guarda
 * dentro del resultado ($2a$10$ + 22 caracteres de sal + 31 de hash), así que cada usuario
 * tiene su propia sal y no hace falta una columna aparte.
 *
 * Los hashes PBKDF2 de la versión anterior se siguen aceptando para no dejar fuera a nadie;
 * el servicio los cambia por BCrypt en el siguiente inicio de sesión correcto.
 */
@Component
public class BcryptPasswordHasher implements PasswordHasher {

    /** Coste 10 = 2^10 rondas (unos 100 ms por hash): lento para un atacante, rápido para un login. */
    public static final int COSTE = 10;
    /**
     * Coste máximo que se acepta verificar. Cada punto duplica el tiempo: un hash de coste 31
     * (importado a propósito) tardaría días por cada intento de login y bloquearía el servidor.
     */
    public static final int COSTE_MAXIMO = 12;
    /** BCrypt solo usa los primeros 72 bytes; más largo se rechaza para que no se ignore nada. */
    public static final int MAX_BYTES = 72;
    /** Formato BCrypt: versión, coste de dos dígitos, 22 caracteres de sal y 31 de hash. */
    public static final Pattern FORMATO = Pattern.compile("^\\$2[aby]\\$(\\d{2})\\$[./A-Za-z0-9]{53}$");

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(COSTE);
    private final PasswordHasher legado = new Pbkdf2PasswordHasher();

    @Override
    public String hash(String password) {
        if (!longitudValida(password)) {
            throw new IllegalArgumentException("La contraseña no debe superar " + MAX_BYTES + " bytes.");
        }
        return bcrypt.encode(password);
    }

    @Override
    public boolean matches(String password, String encoded) {
        if (password == null || encoded == null) {
            return false;
        }
        if (esBcrypt(encoded)) {
            return longitudValida(password) && costeAceptable(encoded) && bcrypt.matches(password, encoded);
        }
        return legado.matches(password, encoded);
    }

    @Override
    public boolean necesitaActualizarse(String encoded) {
        return !esBcrypt(encoded) || bcrypt.upgradeEncoding(encoded);
    }

    public static boolean longitudValida(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }

    /** Coste entre 4 (mínimo de BCrypt) y COSTE_MAXIMO, leído de "$2a$NN$". */
    public static boolean costeAceptable(String encoded) {
        var m = FORMATO.matcher(encoded);
        if (!m.matches()) {
            return false;
        }
        int coste = Integer.parseInt(m.group(1));
        return coste >= 4 && coste <= COSTE_MAXIMO;
    }

    private static boolean esBcrypt(String encoded) {
        return encoded != null && FORMATO.matcher(encoded).matches();
    }
}
