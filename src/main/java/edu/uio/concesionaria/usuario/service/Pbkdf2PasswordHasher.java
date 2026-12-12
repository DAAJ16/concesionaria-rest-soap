package edu.uio.concesionaria.usuario.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * PBKDF2-HMAC-SHA256: formato de las versiones anteriores del proyecto.
 * Ya no es un bean ni se usa para guardar claves nuevas; {@link BcryptPasswordHasher} lo usa
 * solo para verificar los hashes antiguos que aún estén en la base antes de cambiarlos por BCrypt.
 */
public class Pbkdf2PasswordHasher implements PasswordHasher {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 310_000;
    private static final int BYTES_SAL = 16;
    private static final int BITS_CLAVE = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public String hash(String password) {
        byte[] sal = new byte[BYTES_SAL];
        RANDOM.nextBytes(sal);
        return "pbkdf2_sha256$" + ITERACIONES + "$"
                + Base64.getEncoder().encodeToString(sal) + "$"
                + Base64.getEncoder().encodeToString(derivar(password, sal, ITERACIONES));
    }

    @Override
    public boolean matches(String password, String encoded) {
        if (password == null || encoded == null) {
            return false;
        }
        try {
            String[] partes = encoded.split("\\$", -1);
            if (partes.length != 4 || !"pbkdf2_sha256".equals(partes[0])) {
                return false;
            }
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < 1 || iteraciones > 1_000_000) {
                return false;
            }
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            return MessageDigest.isEqual(esperado, derivar(password, sal, iteraciones));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private byte[] derivar(String password, byte[] sal, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), sal, iteraciones, BITS_CLAVE);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo procesar la contraseña", e);
        } finally {
            spec.clearPassword();
        }
    }
}
