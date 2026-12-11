package edu.uio.concesionaria.vehiculo.service;

import edu.uio.concesionaria.marca.repository.MarcaRepository;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.validation.ValidadorBean;
import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

/**
 * Valida y normaliza los datos de un vehículo (SOLID: S). Aplica las anotaciones de VehiculoDatos
 * con Bean Validation y las reglas que dependen de la base (que la marca exista).
 * REST, SOAP y la carga CSV pasan por aquí: las reglas se escriben una sola vez.
 */
@Component
public class VehiculoValidator {

    private static final LocalDate FECHA_MINIMA = LocalDate.of(2000, 1, 1);

    private final ValidadorBean validadorBean;
    private final MarcaRepository marcas;

    public VehiculoValidator(ValidadorBean validadorBean, MarcaRepository marcas) {
        this.validadorBean = validadorBean;
        this.marcas = marcas;
    }

    /** Devuelve los datos limpios: VIN y placa en mayúsculas, placa con guion, estado por defecto. */
    public VehiculoDatos validar(VehiculoDatos d) {
        VehiculoDatos limpio = validarFormato(d);
        if (!marcas.existsById(limpio.marcaId())) {
            throw invalido("marcaId", "La marca seleccionada no existe.");
        }
        return limpio;
    }

    /**
     * Solo las reglas que no consultan la base. La carga CSV usa este método porque resuelve
     * la marca con el catálogo que ya tiene en memoria (no una consulta por fila).
     */
    public VehiculoDatos validarFormato(VehiculoDatos d) {
        validadorBean.validar(d, "del vehículo");
        if (d.fechaIngreso().isBefore(FECHA_MINIMA)) {
            throw invalido("fechaIngreso", "La fecha de ingreso no puede ser anterior al año 2000.");
        }
        return new VehiculoDatos(
                d.vin().trim().toUpperCase(Locale.ROOT),
                normalizarPlaca(d.placa()),
                d.marcaId(),
                d.modelo().trim(),
                d.anio(),
                d.color().trim(),
                d.kilometraje(),
                d.precio(),
                d.fechaIngreso(),
                d.estado() == null || d.estado().isBlank() ? "DISPONIBLE" : d.estado().trim());
    }

    /** "pcd4821" → "PCD-4821"; vacía → null (vehículo nuevo sin placa). */
    public static String normalizarPlaca(String placa) {
        if (placa == null || placa.isBlank()) {
            return null;
        }
        String p = placa.trim().toUpperCase(Locale.ROOT).replace("-", "");
        return p.substring(0, 3) + "-" + p.substring(3);
    }

    private static DatosInvalidosException invalido(String campo, String mensaje) {
        return new DatosInvalidosException(mensaje, Map.of(campo, mensaje));
    }
}
