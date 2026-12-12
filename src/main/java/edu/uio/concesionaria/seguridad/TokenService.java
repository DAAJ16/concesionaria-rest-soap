package edu.uio.concesionaria.seguridad;

import edu.uio.concesionaria.usuario.dto.UsuarioSesion;

import java.util.Optional;

/** Emite y comprueba los tokens de acceso de la concesionaria (SOLID: D, el resto depende de esta interfaz). */
public interface TokenService {

    /** Token firmado para el usuario que inició sesión. */
    String emitir(UsuarioSesion usuario);

    /** Usuario del token, o vacío si la firma no coincide, está mal formado o ya expiró. */
    Optional<UsuarioSesion> verificar(String token);

    /** Invalida el token antes de que venza (cierre de sesión manual o por inactividad). */
    void revocar(String token);
}
