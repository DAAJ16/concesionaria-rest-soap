package edu.uio.concesionaria.importacion.importador;

import edu.uio.concesionaria.importacion.model.TablaImportable;
import edu.uio.concesionaria.shared.validation.IdentificacionValidator;
import edu.uio.concesionaria.usuario.model.Usuario;
import edu.uio.concesionaria.usuario.service.BcryptPasswordHasher;
import edu.uio.concesionaria.usuario.service.UsuarioServiceImpl;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Importación de la tabla usuarios. Aplica las mismas reglas que UsuarioServiceImpl
 * (usuario de 3 a 50 caracteres, cédula ecuatoriana válida y única) y exige que la clave
 * venga ya cifrada con el mismo formato PBKDF2 que usa el sistema, para que las cuentas
 * importadas puedan iniciar sesión. Nunca se guardan claves en texto plano.
 */
@Component
public class UsuarioImportador implements ImportadorTabla<UsuarioImportador.FilaUsuario> {

    /** Usuario validado más su fecha de creación (null = la pone la base de datos). */
    public record FilaUsuario(Usuario usuario, LocalDateTime creadoEn) {
    }

    /** Formato anterior (PBKDF2); se acepta porque el sistema lo cambia por BCrypt en el siguiente login. */
    private static final Pattern PATRON_PBKDF2 =
            Pattern.compile("^pbkdf2_sha256\\$(\\d{1,7})\\$[A-Za-z0-9+/]+={0,2}\\$[A-Za-z0-9+/]+={0,2}$");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss][.SSS]");
    /** Mismo catálogo que la restricción CHECK ck_usuarios_rol de bd.sql. */
    private static final List<String> ROLES = UsuarioServiceImpl.ROLES;
    private static final DateTimeFormatter SOLO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final TablaImportable DEFINICION = new TablaImportable(
            "usuarios",
            "Cuentas de acceso: usuario, clave cifrada (PBKDF2), nombre, rol, cédula y fecha de creación.",
            List.of("username", "password_hash", "nombre_completo", "rol", "cedula", "creado_en"),
            List.of("rol", "creado_en"),
            List.of());

    private final IdentificacionValidator identificacionValidator;

    public UsuarioImportador(IdentificacionValidator identificacionValidator) {
        this.identificacionValidator = identificacionValidator;
    }

    @Override
    public TablaImportable definicion() {
        return DEFINICION;
    }

    @Override
    public void cargarClavesExistentes(Connection conexion, ClavesRegistradas claves) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement("SELECT username, cedula FROM usuarios");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                claves.agregarExistente("username", rs.getString(1));
                claves.agregarExistente("cedula", rs.getString(2));
            }
        }
    }

    @Override
    public FilaUsuario validar(Map<String, String> valores) {
        String username = Campos.obligatorio(valores, "username", 50).toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9._-]{3,50}")) {
            throw new DatoInvalidoException("El usuario \"" + username
                    + "\" debe tener entre 3 y 50 caracteres: letras, números, punto, guion o guion bajo.");
        }
        String hash = Campos.obligatorio(valores, "password_hash", 255);
        validarHash(hash);
        String nombre = Campos.obligatorio(valores, "nombre_completo", 120);
        String rol = Campos.texto(valores, "rol").toUpperCase(Locale.ROOT);
        if (rol.isEmpty()) {
            rol = UsuarioServiceImpl.ROL_POR_DEFECTO;
        } else if (!ROLES.contains(rol)) {
            throw new DatoInvalidoException("El rol \"" + rol + "\" no existe; use " + String.join(", ", ROLES) + ".");
        }
        identificacionValidator.motivoInvalidez(valores.get("cedula")).ifPresent(motivo -> {
            throw new DatoInvalidoException("Cédula \"" + Campos.texto(valores, "cedula") + "\": " + motivo);
        });
        String cedula = identificacionValidator.normalizar(valores.get("cedula"));
        LocalDateTime creadoEn = fecha(Campos.texto(valores, "creado_en"));
        return new FilaUsuario(new Usuario(username, hash, nombre, rol, cedula), creadoEn);
    }

    /** Solo se importan hashes (nunca claves en texto plano): BCrypt, o PBKDF2 del formato anterior. */
    private static void validarHash(String hash) {
        Matcher bcrypt = BcryptPasswordHasher.FORMATO.matcher(hash);
        if (bcrypt.matches()) {
            if (!BcryptPasswordHasher.costeAceptable(hash)) {
                throw new DatoInvalidoException("password_hash BCrypt tiene coste " + bcrypt.group(1)
                        + "; debe estar entre 04 y " + BcryptPasswordHasher.COSTE_MAXIMO + ".");
            }
            return;
        }
        Matcher pbkdf2 = PATRON_PBKDF2.matcher(hash);
        if (!pbkdf2.matches()) {
            throw new DatoInvalidoException(
                    "password_hash debe ser un hash BCrypt ($2a$10$ + 53 caracteres) o del formato anterior pbkdf2_sha256$iteraciones$sal$hash.");
        }
        int iteraciones = Integer.parseInt(pbkdf2.group(1));
        if (iteraciones < 1 || iteraciones > 1_000_000) {
            throw new DatoInvalidoException("password_hash tiene " + iteraciones
                    + " iteraciones; deben estar entre 1 y 1.000.000.");
        }
    }

    private LocalDateTime fecha(String texto) {
        if (texto.isEmpty()) {
            return null;
        }
        String normal = texto.replace('T', ' ');
        LocalDateTime valor;
        try {
            valor = normal.length() == 10
                    ? java.time.LocalDate.parse(normal, SOLO_FECHA).atStartOfDay()
                    : LocalDateTime.parse(normal, FECHA_HORA);
        } catch (DateTimeParseException e) {
            throw new DatoInvalidoException("creado_en \"" + texto
                    + "\" no es una fecha válida; use el formato AAAA-MM-DD HH:MM:SS.");
        }
        if (valor.isAfter(LocalDateTime.now().plusMinutes(5))) {
            throw new DatoInvalidoException("creado_en \"" + texto + "\" es una fecha futura.");
        }
        return valor;
    }

    @Override
    public List<ClaveUnica> clavesUnicas(FilaUsuario fila) {
        return List.of(
                new ClaveUnica("username", "el usuario", fila.usuario().username()),
                new ClaveUnica("cedula", "la cédula", fila.usuario().cedula()));
    }

    @Override
    public String sqlInsercion() {
        return "INSERT INTO usuarios (username, password_hash, nombre_completo, rol, cedula, creado_en) "
                + "VALUES (?, ?, ?, ?, ?, COALESCE(?, CURRENT_TIMESTAMP)) ON CONFLICT DO NOTHING";
    }

    @Override
    public void asignar(PreparedStatement ps, FilaUsuario fila) throws SQLException {
        Usuario u = fila.usuario();
        ps.setString(1, u.username());
        ps.setString(2, u.passwordHash());
        ps.setString(3, u.nombreCompleto());
        ps.setString(4, u.rol());
        ps.setString(5, u.cedula());
        if (fila.creadoEn() == null) {
            ps.setNull(6, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(6, Timestamp.valueOf(fila.creadoEn()));
        }
    }
}
