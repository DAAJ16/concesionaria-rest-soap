package edu.uio.concesionaria.usuario.repository;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.usuario.model.Usuario;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Implementación PostgreSQL de usuarios con JDBC. */
@Repository
public class JdbcUsuarioRepository implements UsuarioRepository {

    private final JdbcClient jdbc;

    public JdbcUsuarioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Usuario> findByUsername(String username) {
        return jdbc.sql("""
                SELECT username, password_hash, nombre_completo, rol, cedula
                FROM usuarios WHERE username = :u""")
                .param("u", username)
                .query((rs, n) -> new Usuario(
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("nombre_completo"),
                        rs.getString("rol"),
                        rs.getString("cedula")))
                .optional();
    }

    @Override
    public boolean existsByUsername(String username) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM usuarios WHERE username = :v)")
                .param("v", username).query(Boolean.class).single();
    }

    @Override
    public boolean existsByCedula(String cedula) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM usuarios WHERE cedula = :v)")
                .param("v", cedula).query(Boolean.class).single();
    }

    @Override
    public Usuario insert(Usuario u) {
        try {
            jdbc.sql("""
                    INSERT INTO usuarios (username, password_hash, nombre_completo, rol, cedula)
                    VALUES (:username, :hash, :nombre, :rol, :cedula)""")
                    .param("username", u.username())
                    .param("hash", u.passwordHash())
                    .param("nombre", u.nombreCompleto())
                    .param("rol", u.rol())
                    .param("cedula", u.cedula())
                    .update();
            return u;
        } catch (DuplicateKeyException e) {
            String detalle = String.valueOf(e.getMostSpecificCause().getMessage());
            throw detalle.contains("cedula")
                    ? new DatosDuplicadosException("Ya existe una cuenta registrada con esa cédula.")
                    : new DatosDuplicadosException("Ese nombre de usuario ya está registrado.");
        }
    }

    @Override
    public boolean actualizarClave(String username, String passwordHash) {
        return jdbc.sql("UPDATE usuarios SET password_hash = :hash WHERE username = :username")
                .param("hash", passwordHash)
                .param("username", username)
                .update() > 0;
    }
}
