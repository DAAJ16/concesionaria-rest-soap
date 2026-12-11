package edu.uio.concesionaria.usuario.model;

/** Datos para crear una cuenta, independientes del canal (REST o SOAP). */
public record RegistroUsuario(String username, String password, String nombre, String cedula) {
}
