package edu.uio.concesionaria.soap.endpoint;

import edu.uio.concesionaria.importacion.model.ErrorFila;
import edu.uio.concesionaria.importacion.model.ResumenImportacion;
import edu.uio.concesionaria.importacion.model.TablaImportable;
import edu.uio.concesionaria.soap.schema.ConteoErroresSoap;
import edu.uio.concesionaria.soap.schema.ErrorFilaSoap;
import edu.uio.concesionaria.soap.schema.ImportacionSoap;
import edu.uio.concesionaria.soap.schema.TablaImportacionSoap;

import java.time.Instant;

/** Conversión del modelo de la carga masiva a los tipos XML del contrato SOAP. */
final class ImportacionSoapMapper {

    private ImportacionSoapMapper() {
    }

    static TablaImportacionSoap tabla(TablaImportable t) {
        TablaImportacionSoap x = new TablaImportacionSoap();
        x.nombre = t.nombre();
        x.descripcion = t.descripcion();
        x.columna.addAll(t.columnas());
        x.opcional.addAll(t.opcionales());
        x.ignorada.addAll(t.ignoradas());
        return x;
    }

    static ImportacionSoap importacion(ResumenImportacion r) {
        ImportacionSoap x = new ImportacionSoap();
        x.id = r.id();
        x.tabla = r.tabla();
        x.archivo = r.archivo();
        x.tamanoBytes = r.tamanoBytes();
        x.usuario = r.usuario();
        x.estado = r.estado().name();
        x.mensaje = r.mensaje();
        x.totalRegistros = r.totalRegistros();
        x.procesados = r.procesados();
        x.insertados = r.insertados();
        x.errores = r.errores();
        x.porcentaje = r.porcentaje();
        x.duracionMs = r.duracionMs();
        x.registrosPorSegundo = r.registrosPorSegundo();
        x.creadaEn = fecha(r.creadaEn());
        x.iniciadaEn = fecha(r.iniciadaEn());
        x.finalizadaEn = fecha(r.finalizadaEn());
        r.erroresPorTipo().forEach((tipo, cantidad) -> {
            ConteoErroresSoap c = new ConteoErroresSoap();
            c.tipo = tipo.name();
            c.cantidad = cantidad;
            c.primerError = error(r.primerErrorPorTipo().get(tipo));
            x.conteoErrores.add(c);
        });
        r.detalleErrores().forEach(e -> x.errorFila.add(error(e)));
        x.detalleLimite = r.detalleLimite();
        return x;
    }

    private static ErrorFilaSoap error(ErrorFila e) {
        if (e == null) {
            return null;
        }
        ErrorFilaSoap x = new ErrorFilaSoap();
        x.fila = e.fila();
        x.tipo = e.tipo().name();
        x.motivo = e.motivo();
        return x;
    }

    /** xs:dateTime en UTC (ISO-8601), o null si todavía no ocurrió. */
    private static String fecha(Instant instante) {
        return instante == null ? null : instante.toString();
    }
}
