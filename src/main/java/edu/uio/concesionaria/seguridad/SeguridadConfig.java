package edu.uio.concesionaria.seguridad;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Rutas REST que exigen JWT. Login, registro y validación de cédula quedan abiertos. */
@Configuration
public class SeguridadConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    public SeguridadConfig(JwtInterceptor jwtInterceptor) {
        this.jwtInterceptor = jwtInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns("/api/v1/auth/login", "/api/v1/auth/registro", "/api/v1/auth/validar-cedula");
    }
}
