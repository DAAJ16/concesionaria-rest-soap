package edu.uio.concesionaria.usuario.service;

import edu.uio.concesionaria.usuario.model.Usuario;

import java.util.Optional;

/** Inicio de sesión (SOLID: I, separado del registro). */
public interface AutenticacionService {
    Optional<Usuario> autenticar(String username, String password);
}
