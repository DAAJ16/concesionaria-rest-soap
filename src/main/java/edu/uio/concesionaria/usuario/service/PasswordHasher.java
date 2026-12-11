package edu.uio.concesionaria.usuario.service;

/** Contrato para cifrar y verificar contraseñas (SOLID: D y O). */
public interface PasswordHasher {
    String hash(String password);
    boolean matches(String password, String encoded);
}
