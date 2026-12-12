package edu.uio.concesionaria.usuario.service;

/** Contrato para cifrar y verificar contraseñas (SOLID: D y O). */
public interface PasswordHasher {

    /** Hash nuevo con su propia sal aleatoria: la misma clave nunca da dos veces el mismo resultado. */
    String hash(String password);

    /** Compara la clave escrita con el hash guardado, sin descifrar nada. */
    boolean matches(String password, String encoded);

    /**
     * True si el hash guardado usa un formato o un coste antiguo y conviene reemplazarlo
     * la próxima vez que el usuario entre con su clave correcta.
     */
    default boolean necesitaActualizarse(String encoded) {
        return false;
    }
}
