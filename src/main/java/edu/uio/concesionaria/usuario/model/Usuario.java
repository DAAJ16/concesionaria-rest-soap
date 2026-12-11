package edu.uio.concesionaria.usuario.model;

/** Entidad de dominio: un usuario (vendedor) de la concesionaria (tabla usuarios). */
public record Usuario(
        String username,
        String passwordHash,
        String nombreCompleto,
        String rol,
        String cedula
) {
}
