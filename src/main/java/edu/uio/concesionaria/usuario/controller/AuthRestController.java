package edu.uio.concesionaria.usuario.controller;

import edu.uio.concesionaria.seguridad.JwtInterceptor;
import edu.uio.concesionaria.seguridad.TokenService;
import edu.uio.concesionaria.shared.exception.NoAutenticadoException;
import edu.uio.concesionaria.usuario.dto.LoginRequest;
import edu.uio.concesionaria.usuario.dto.RegistroRequest;
import edu.uio.concesionaria.usuario.dto.SesionResponse;
import edu.uio.concesionaria.usuario.dto.UsuarioSesion;
import edu.uio.concesionaria.usuario.service.AutenticacionService;
import edu.uio.concesionaria.usuario.service.RegistroUsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador REST de acceso con JWT: login, registro en dos pasos y sesión.
 *
 * POST /api/v1/auth/login           -> 200 {token, usuario} / 400 / 401
 * GET  /api/v1/auth/validar-cedula  -> 200 / 400 / 409 (paso 1 del registro)
 * POST /api/v1/auth/registro        -> 201 {token, usuario} / 400 / 409 (paso 2)
 * GET  /api/v1/auth/sesion          -> 200 / 401 (requiere el token)
 * POST /api/v1/auth/logout          -> 204 (el token queda revocado; el frontend también lo borra)
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthRestController {

    private final AutenticacionService autenticacionService;
    private final RegistroUsuarioService registroService;
    private final TokenService tokenService;

    public AuthRestController(AutenticacionService autenticacionService, RegistroUsuarioService registroService,
                              TokenService tokenService) {
        this.autenticacionService = autenticacionService;
        this.registroService = registroService;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest datos) {
        return autenticacionService.autenticar(datos.username(), datos.password())
                .map(u -> conToken(UsuarioSesion.de(u)))
                .orElseThrow(() -> new NoAutenticadoException("Usuario o contraseña incorrectos."));
    }

    @GetMapping("/validar-cedula")
    public Map<String, String> validarCedula(@RequestParam(required = false) String cedula) {
        String valida = registroService.validarCedulaDisponible(cedula);
        return Map.of("valida", "true", "cedula", valida, "mensaje", "Cédula válida");
    }

    @PostMapping("/registro")
    public ResponseEntity<SesionResponse> registrar(@Valid @RequestBody RegistroRequest datos) {
        UsuarioSesion usuario = UsuarioSesion.de(registroService.registrar(datos.toRegistro()));
        return ResponseEntity.status(HttpStatus.CREATED).body(conToken(usuario));
    }

    @GetMapping("/sesion")
    public UsuarioSesion sesion(@RequestAttribute(JwtInterceptor.USUARIO) UsuarioSesion usuario) {
        return usuario;
    }

    /** Cierre de sesión (botón o inactividad): el token deja de valer en el servidor. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        tokenService.revocar(autorizacion.substring("Bearer ".length()).trim());
        return ResponseEntity.noContent().build();
    }

    private SesionResponse conToken(UsuarioSesion usuario) {
        return new SesionResponse(tokenService.emitir(usuario), usuario);
    }
}
