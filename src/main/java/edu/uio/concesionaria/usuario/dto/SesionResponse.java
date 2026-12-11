package edu.uio.concesionaria.usuario.dto;

/** Respuesta de login y registro: el JWT que el frontend envía en cada petición y el usuario. */
public record SesionResponse(String token, UsuarioSesion usuario) {
}
