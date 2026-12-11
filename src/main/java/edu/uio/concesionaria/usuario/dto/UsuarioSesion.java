package edu.uio.concesionaria.usuario.dto;

import edu.uio.concesionaria.usuario.model.Usuario;

/** Datos del usuario que viajan en el JWT y se devuelven al frontend (nunca la clave). */
public record UsuarioSesion(String username, String nombre, String rol) {

    public static UsuarioSesion de(Usuario u) {
        return new UsuarioSesion(u.username(), u.nombreCompleto(), u.rol());
    }
}
