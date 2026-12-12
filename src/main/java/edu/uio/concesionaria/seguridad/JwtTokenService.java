package edu.uio.concesionaria.seguridad;

import edu.uio.concesionaria.usuario.dto.UsuarioSesion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT firmado con HMAC-SHA256 (HS256): header.payload.firma, cada parte en Base64URL.
 *
 * payload = { sub: usuario, nombre, rol, jti: id único, iat: emitido, exp: vence } (segundos desde 1970).
 * Al cerrar sesión el jti queda en una lista de revocados hasta que el token vence, así que
 * un token copiado deja de servir aunque su firma y su fecha sigan siendo válidas.
 * La clave sale de la variable de entorno JWT_SECRET; si alguien cambia el payload, la firma
 * deja de coincidir y el token se rechaza.
 */
@Service
public class JwtTokenService implements TokenService {

    private static final String HEADER = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final byte[] clave;
    private final Duration duracion;
    private final Clock reloj;
    /** jti revocado -> segundo en que vence su token (después ya no hace falta guardarlo). */
    private final Map<String, Long> revocados = new ConcurrentHashMap<>();

    @Autowired
    public JwtTokenService(@Value("${concesionaria.jwt.secret}") String secreto, @Value("${concesionaria.jwt.horas:8}") long horas) {
        this(secreto, Duration.ofHours(horas), Clock.systemUTC());
    }

    JwtTokenService(String secreto, Duration duracion, Clock reloj) {
        if (secreto == null || secreto.length() < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener 32 caracteres o más (ver .env.example).");
        }
        this.clave = secreto.getBytes(StandardCharsets.UTF_8);
        this.duracion = duracion;
        this.reloj = reloj;
    }

    @Override
    public String emitir(UsuarioSesion usuario) {
        long ahora = reloj.instant().getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", usuario.username());
        payload.put("nombre", usuario.nombre());
        payload.put("rol", usuario.rol());
        payload.put("jti", UUID.randomUUID().toString());
        payload.put("iat", ahora);
        payload.put("exp", ahora + duracion.toSeconds());
        String cuerpo = HEADER + "." + base64Url(JSON.writeValueAsBytes(payload));
        return cuerpo + "." + base64Url(firmar(cuerpo));
    }

    @Override
    public Optional<UsuarioSesion> verificar(String token) {
        return leerPayload(token)
                .filter(p -> !revocados.containsKey(String.valueOf(p.get("jti"))))
                .map(p -> new UsuarioSesion(String.valueOf(p.get("sub")),
                        String.valueOf(p.get("nombre")), String.valueOf(p.get("rol"))));
    }

    @Override
    public void revocar(String token) {
        long ahora = reloj.instant().getEpochSecond();
        revocados.values().removeIf(exp -> exp <= ahora);
        leerPayload(token).ifPresent(p ->
                revocados.put(String.valueOf(p.get("jti")), ((Number) p.get("exp")).longValue()));
    }

    /** Payload del token si la firma coincide y no ha vencido. */
    private Optional<Map<?, ?>> leerPayload(String token) {
        if (token == null) {
            return Optional.empty();
        }
        String[] partes = token.split("\\.", -1);
        if (partes.length != 3 || !HEADER.equals(partes[0])) {
            return Optional.empty();
        }
        try {
            byte[] firma = Base64.getUrlDecoder().decode(partes[2]);
            if (!MessageDigest.isEqual(firma, firmar(partes[0] + "." + partes[1]))) {
                return Optional.empty();
            }
            Map<?, ?> payload = JSON.readValue(Base64.getUrlDecoder().decode(partes[1]), Map.class);
            if (!(payload.get("exp") instanceof Number exp) || exp.longValue() <= reloj.instant().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(payload);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private byte[] firmar(String datos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(clave, "HmacSHA256"));
            return mac.doFinal(datos.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
