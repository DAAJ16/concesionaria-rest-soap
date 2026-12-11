package edu.uio.concesionaria.usuario.service;

import edu.uio.concesionaria.usuario.model.RegistroUsuario;
import edu.uio.concesionaria.usuario.model.Usuario;

/** Registro y consulta de cuentas (SOLID: I). */
public interface RegistroUsuarioService {
    /** Paso 1 del registro: lanza excepción si la cédula es inválida o ya tiene cuenta. */
    String validarCedulaDisponible(String cedula);
    Usuario registrar(RegistroUsuario datos);
    Usuario consultar(String username);
}
