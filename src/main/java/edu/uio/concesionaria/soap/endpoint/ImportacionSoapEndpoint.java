package edu.uio.concesionaria.soap.endpoint;

import edu.uio.concesionaria.importacion.service.ImportacionService;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.soap.config.SoapConfig;
import edu.uio.concesionaria.soap.schema.*;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Endpoint SOAP de la carga masiva de archivos CSV (controlador del canal SOAP).
 *
 * ListarTablasImportacion -> tablas que aceptan carga y sus columnas
 * IniciarImportacion      -> recibe el CSV (Base64) y lo pone en cola; devuelve el id
 * ConsultarImportacion    -> avance, estadísticas reales y errores por fila
 * ListarImportaciones     -> cargas recientes
 *
 * La usa la pantalla del sistema externo (simulador), igual que las demás operaciones SOAP.
 */
@Endpoint
public class ImportacionSoapEndpoint {

    private static final String NS = SoapConfig.NAMESPACE;
    /** Quién aparece como autor de la carga en el historial. */
    private static final String ORIGEN = "sistema externo";

    private final ImportacionService importacionService;

    public ImportacionSoapEndpoint(ImportacionService importacionService) {
        this.importacionService = importacionService;
    }

    @PayloadRoot(namespace = NS, localPart = "ListarTablasImportacionRequest")
    @ResponsePayload
    public ListarTablasImportacionResponse tablas(@RequestPayload ListarTablasImportacionRequest request) {
        ListarTablasImportacionResponse r = new ListarTablasImportacionResponse();
        importacionService.tablas().forEach(t -> r.tabla.add(ImportacionSoapMapper.tabla(t)));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "IniciarImportacionRequest")
    @ResponsePayload
    public IniciarImportacionResponse iniciar(@RequestPayload IniciarImportacionRequest request) {
        byte[] contenido = request.contenido == null ? new byte[0] : request.contenido;
        IniciarImportacionResponse r = new IniciarImportacionResponse();
        try {
            r.importacion = ImportacionSoapMapper.importacion(importacionService.iniciar(request.tabla,
                    request.nombreArchivo, contenido.length, new ByteArrayInputStream(contenido), ORIGEN));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo recibido", e);
        }
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "ConsultarImportacionRequest")
    @ResponsePayload
    public ConsultarImportacionResponse consultar(@RequestPayload ConsultarImportacionRequest request) {
        ConsultarImportacionResponse r = new ConsultarImportacionResponse();
        r.importacion = importacionService.consultar(request.id == null ? "" : request.id.trim())
                .map(ImportacionSoapMapper::importacion)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe la importación " + request.id + " (el historial se borra al reiniciar el servidor)."));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "ListarImportacionesRequest")
    @ResponsePayload
    public ListarImportacionesResponse listar(@RequestPayload ListarImportacionesRequest request) {
        ListarImportacionesResponse r = new ListarImportacionesResponse();
        importacionService.recientes().forEach(i -> r.importacion.add(ImportacionSoapMapper.importacion(i)));
        return r;
    }
}
