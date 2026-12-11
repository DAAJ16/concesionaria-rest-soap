package edu.uio.concesionaria.usuario.dto;

import jakarta.validation.constraints.NotBlank;

/** JSON de entrada de POST /api/v1/auth/login. */
public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio.") String username,
        @NotBlank(message = "La contraseña es obligatoria.") String password) {
}
