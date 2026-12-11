package edu.uio.concesionaria.usuario.dto;

import edu.uio.concesionaria.shared.validation.CedulaEcuatoriana;
import edu.uio.concesionaria.usuario.model.RegistroUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** JSON de entrada de POST /api/v1/auth/registro (Bean Validation con @Valid). */
public record RegistroRequest(
        @NotBlank(message = "El usuario es obligatorio.")
        @Pattern(regexp = "^\\s*[A-Za-z0-9._-]{3,50}\\s*$",
                message = "El usuario debe tener entre 3 y 50 caracteres: letras, números, punto, guion o guion bajo.")
        String username,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 8, max = 100, message = "La contraseña debe tener entre 8 y 100 caracteres.")
        String password,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 120, message = "El nombre no debe superar 120 caracteres.")
        String nombre,

        @NotBlank(message = "La cédula es obligatoria.")
        @CedulaEcuatoriana
        String cedula) {

    public RegistroUsuario toRegistro() {
        return new RegistroUsuario(username, password, nombre, cedula);
    }
}
