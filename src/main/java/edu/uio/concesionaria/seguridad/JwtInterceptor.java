package edu.uio.concesionaria.seguridad;

import edu.uio.concesionaria.shared.exception.NoAutenticadoException;
import edu.uio.concesionaria.usuario.dto.UsuarioSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Protege /api/v1/**: exige "Authorization: Bearer <jwt>" válido y deja el usuario en la
 * petición (atributo USUARIO) para los controladores. Sin token responde 401 con ApiError.
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    public static final String USUARIO = "concesionaria.usuario";

    private final TokenService tokenService;

    public JwtInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true;
        }
        String cabecera = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            throw new NoAutenticadoException("Inicie sesión para continuar (falta el token).");
        }
        UsuarioSesion usuario = tokenService.verificar(cabecera.substring(7).trim())
                .orElseThrow(() -> new NoAutenticadoException("La sesión expiró o el token no es válido. Inicie sesión de nuevo."));
        request.setAttribute(USUARIO, usuario);
        return true;
    }
}
