package edu.uio.concesionaria.importacion;

import edu.uio.concesionaria.importacion.importador.ClaveUnica;
import edu.uio.concesionaria.importacion.importador.ClavesRegistradas;
import edu.uio.concesionaria.importacion.importador.DatoInvalidoException;
import edu.uio.concesionaria.importacion.importador.UsuarioImportador;
import edu.uio.concesionaria.importacion.importador.VehiculoImportador;
import edu.uio.concesionaria.shared.validation.ValidadorBean;
import edu.uio.concesionaria.vehiculo.MemoriaRepos;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoValidator;
import edu.uio.concesionaria.shared.validation.CedulaEcuatorianaValidator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportadoresTest {

    private final CedulaEcuatorianaValidator cedulas = new CedulaEcuatorianaValidator();
    private final VehiculoImportador vehiculos = new VehiculoImportador(new VehiculoValidator(
            new ValidadorBean(jakarta.validation.Validation.buildDefaultValidatorFactory().getValidator()),
            new MemoriaRepos.Marcas()));
    private final UsuarioImportador usuarios = new UsuarioImportador(cedulas);

    @Test
    void vehiculoValidoSeNormalizaYElInvalidoIndicaElMotivo() {
        vehiculos.usarCatalogo(Map.of("Toyota", 1L, "Great Wall", 10L));
        Vehiculo v = vehiculos.validar(Map.of("vin", "lgwmtvak30x289078", "placa", "pbx3390", "marca", " great wall ",
                "modelo", "Poer", "anio", "2024", "color", "Blanco", "kilometraje", "0", "precio", "32990.00",
                "fecha_ingreso", "2025-02-14", "estado", ""));
        assertEquals("LGWMTVAK30X289078", v.vin());
        assertEquals("PBX-3390", v.placa());
        assertEquals(10L, v.marcaId());
        assertEquals(Origen.CARGA_CSV, v.origen());

        DatoInvalidoException marca = assertThrows(DatoInvalidoException.class, () -> vehiculos.validar(Map.of(
                "vin", "LGWMTVAK30X289078", "marca", "Ferrari", "modelo", "X", "anio", "2024", "color", "Rojo",
                "kilometraje", "0", "precio", "1", "fecha_ingreso", "2025-02-14")));
        assertTrue(marca.getMessage().contains("Ferrari"));
        DatoInvalidoException fecha = assertThrows(DatoInvalidoException.class, () -> vehiculos.validar(Map.of(
                "vin", "LGWMTVAK30X289078", "marca", "Toyota", "modelo", "X", "anio", "2024", "color", "Rojo",
                "kilometraje", "0", "precio", "1", "fecha_ingreso", "2025-02-30")));
        assertTrue(fecha.getMessage().contains("2025-02-30"));
        assertThrows(DatoInvalidoException.class, () -> vehiculos.validar(Map.of(
                "vin", "LGWMTVAK30X289078", "marca", "Toyota", "modelo", "X", "anio", "dos mil", "color", "Rojo",
                "kilometraje", "0", "precio", "1", "fecha_ingreso", "2025-02-14")));
    }

    @Test
    void usuarioAceptaHashBcryptYRechazaCosteFueraDeRango() {
        String bcrypt = new edu.uio.concesionaria.usuario.service.BcryptPasswordHasher().hash("Concesionaria2026");
        var ok = usuarios.validar(Map.of("username", "ana.torres", "password_hash", bcrypt, "nombre_completo", "Ana Torres",
                "rol", "ADMIN", "cedula", "1710034065", "creado_en", ""));
        assertEquals(bcrypt, ok.usuario().passwordHash());
        for (String coste : new String[] {"99", "31", "13", "03"}) {
            String fuera = "$2a$" + coste + "$" + bcrypt.substring(7);
            assertThrows(DatoInvalidoException.class, () -> usuarios.validar(Map.of("username", "ana", "password_hash", fuera,
                    "nombre_completo", "Ana", "rol", "", "cedula", "1710034065", "creado_en", "")), "coste " + coste);
        }
    }

    @Test
    void usuarioAceptaHashPbkdf2AnteriorYExigeFechaValida() {
        String hash = "pbkdf2_sha256$310000$XmUePSjtP1j71fbxZzpDVA==$eU1sVoxhmqU/2oglS/lFG0ns6kgKJMBbE9ymzSNTZeA=";
        var ok = usuarios.validar(Map.of("username", "Ana.Torres", "password_hash", hash, "nombre_completo", "Ana Torres",
                "rol", "", "cedula", "1710034065", "creado_en", "2025-03-01 08:30:00"));
        assertEquals("ana.torres", ok.usuario().username());
        assertEquals("VENDEDOR", ok.usuario().rol());

        assertThrows(DatoInvalidoException.class, () -> usuarios.validar(Map.of("username", "ana", "password_hash", "clave123",
                "nombre_completo", "Ana", "rol", "", "cedula", "1710034065", "creado_en", "")));
        assertThrows(DatoInvalidoException.class, () -> usuarios.validar(Map.of("username", "ana", "password_hash", hash,
                "nombre_completo", "Ana", "rol", "", "cedula", "1710034065", "creado_en", "31/12/2025")));
    }

    @Test
    void duplicadosIndicanSiExistenEnLaBaseOEnOtraFila() {
        ClavesRegistradas claves = new ClavesRegistradas();
        claves.agregarExistente("vin", "JTDXK2DEG0D830166");
        assertTrue(claves.reservar(List.of(new ClaveUnica("vin", "el VIN", "JTDXK2DEG0D830166")), 2)
                .contains("ya existe en la base de datos"));
        assertNull(claves.reservar(List.of(new ClaveUnica("vin", "el VIN", "KNAJV3KHWMG993518")), 3));
        assertTrue(claves.reservar(List.of(new ClaveUnica("vin", "el VIN", "KNAJV3KHWMG993518")), 9)
                .contains("fila 3"));
    }
}
