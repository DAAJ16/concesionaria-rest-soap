package edu.uio.concesionaria.usuario.repository;

import edu.uio.concesionaria.usuario.model.Usuario;

import java.util.Optional;

/** Contrato de persistencia de usuarios (SOLID: D). */
public interface UsuarioRepository {
    Optional<Usuario> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByCedula(String cedula);
    Usuario insert(Usuario usuario);

    /** Cambia el hash de la contraseña. Devuelve false si el usuario no existe. */
    boolean actualizarClave(String username, String passwordHash);
}
