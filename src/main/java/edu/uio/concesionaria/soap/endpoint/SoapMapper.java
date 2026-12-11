package edu.uio.concesionaria.soap.endpoint;

import edu.uio.concesionaria.marca.model.Marca;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.validation.Conversion;
import edu.uio.concesionaria.soap.schema.MarcaSoap;
import edu.uio.concesionaria.soap.schema.UsuarioSoap;
import edu.uio.concesionaria.soap.schema.VehiculoEntradaSoap;
import edu.uio.concesionaria.soap.schema.VehiculoSoap;
import edu.uio.concesionaria.usuario.model.Usuario;
import edu.uio.concesionaria.vehiculo.dto.VehiculoDatos;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;

/** Conversión entre los tipos XML del contrato SOAP y el modelo de dominio (SOLID: S). */
final class SoapMapper {

    private SoapMapper() {
    }

    static VehiculoSoap vehiculo(Vehiculo v) {
        VehiculoSoap x = new VehiculoSoap();
        x.id = v.id();
        x.vin = v.vin();
        x.placa = v.placa();
        x.marca = v.marca();
        x.modelo = v.modelo();
        x.anio = v.anio();
        x.color = v.color();
        x.kilometraje = v.kilometraje();
        x.precio = v.precio();
        x.fechaIngreso = v.fechaIngreso().toString();
        x.estado = v.estado().name();
        x.origen = v.origen().name();
        return x;
    }

    static MarcaSoap marca(Marca m) {
        MarcaSoap x = new MarcaSoap();
        x.id = m.id();
        x.nombre = m.nombre();
        x.paisOrigen = m.paisOrigen();
        return x;
    }

    /** Los números y la fecha llegan como texto: si no se pueden convertir se responde un Fault claro. */
    static VehiculoDatos datos(VehiculoEntradaSoap x, long marcaId) {
        return new VehiculoDatos(
                x.vin,
                x.placa,
                marcaId,
                x.modelo,
                Conversion.entero(x.anio, "anio", "El año"),
                x.color,
                Conversion.entero(x.kilometraje, "kilometraje", "El kilometraje"),
                Conversion.decimal(x.precio, "precio", "El precio"),
                Conversion.fecha(x.fechaIngreso, "fechaIngreso", "La fecha de ingreso"),
                x.estado);
    }

    static VehiculoEntradaSoap requerido(VehiculoEntradaSoap x) {
        if (x == null) {
            throw new DatosInvalidosException("Los datos del vehículo son obligatorios.");
        }
        return x;
    }

    static UsuarioSoap usuario(Usuario u) {
        UsuarioSoap x = new UsuarioSoap();
        x.username = u.username();
        x.nombre = u.nombreCompleto();
        x.rol = u.rol();
        x.cedula = u.cedula();
        return x;
    }

    static long id(Long id) {
        if (id == null || id <= 0) {
            throw new DatosInvalidosException("El id debe ser un número mayor que 0.");
        }
        return id;
    }
}
