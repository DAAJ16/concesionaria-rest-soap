package edu.uio.concesionaria.soap.endpoint;

import edu.uio.concesionaria.marca.service.MarcaService;
import edu.uio.concesionaria.shared.model.Pagina;
import edu.uio.concesionaria.soap.config.SoapConfig;
import edu.uio.concesionaria.soap.schema.*;
import edu.uio.concesionaria.vehiculo.model.FiltroVehiculos;
import edu.uio.concesionaria.vehiculo.model.Origen;
import edu.uio.concesionaria.vehiculo.model.Vehiculo;
import edu.uio.concesionaria.vehiculo.service.VehiculoConsultaService;
import edu.uio.concesionaria.vehiculo.service.VehiculoGestionService;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

/**
 * Endpoint SOAP de marcas y vehículos (controlador del canal SOAP) para el sistema externo
 * RutaAndina Importaciones. Usa los mismos servicios que VehiculoRestController: no repite
 * reglas de negocio ni acceso a datos. Los datos inválidos responden un SOAP Fault "Client"
 * con el mismo mensaje que REST.
 */
@Endpoint
public class VehiculoSoapEndpoint {

    private static final String NS = SoapConfig.NAMESPACE;

    private final VehiculoConsultaService consultaService;
    private final VehiculoGestionService gestionService;
    private final MarcaService marcaService;

    public VehiculoSoapEndpoint(VehiculoConsultaService consultaService, VehiculoGestionService gestionService,
                                MarcaService marcaService) {
        this.consultaService = consultaService;
        this.gestionService = gestionService;
        this.marcaService = marcaService;
    }

    @PayloadRoot(namespace = NS, localPart = "ListarMarcasRequest")
    @ResponsePayload
    public ListarMarcasResponse listarMarcas(@RequestPayload ListarMarcasRequest request) {
        ListarMarcasResponse r = new ListarMarcasResponse();
        marcaService.listar().forEach(m -> r.marca.add(SoapMapper.marca(m)));
        return r;
    }

    /** Operación "consultar" del sistema externo: busca por el VIN (clave natural). */
    @PayloadRoot(namespace = NS, localPart = "ConsultarVehiculoPorVinRequest")
    @ResponsePayload
    public ConsultarVehiculoPorVinResponse consultarPorVin(@RequestPayload ConsultarVehiculoPorVinRequest request) {
        ConsultarVehiculoPorVinResponse r = new ConsultarVehiculoPorVinResponse();
        r.vehiculo = SoapMapper.vehiculo(consultaService.obtenerPorVin(request.vin));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "ObtenerVehiculoRequest")
    @ResponsePayload
    public ObtenerVehiculoResponse obtener(@RequestPayload ObtenerVehiculoRequest request) {
        ObtenerVehiculoResponse r = new ObtenerVehiculoResponse();
        r.vehiculo = SoapMapper.vehiculo(consultaService.obtener(SoapMapper.id(request.id)));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "ListarVehiculosRequest")
    @ResponsePayload
    public ListarVehiculosResponse listar(@RequestPayload ListarVehiculosRequest request) {
        int pagina = request.pagina == null ? 0 : request.pagina;
        int tamano = request.tamano == null ? 20 : request.tamano;
        Pagina<Vehiculo> p = consultaService.buscar(new FiltroVehiculos(null, null, null, pagina, tamano));
        ListarVehiculosResponse r = new ListarVehiculosResponse();
        r.total = p.total();
        p.elementos().forEach(v -> r.vehiculo.add(SoapMapper.vehiculo(v)));
        return r;
    }

    /** Operación "registrar" del sistema externo: el vehículo queda con origen IMPORTADORA. */
    @PayloadRoot(namespace = NS, localPart = "RegistrarVehiculoRequest")
    @ResponsePayload
    public RegistrarVehiculoResponse registrar(@RequestPayload RegistrarVehiculoRequest request) {
        VehiculoEntradaSoap x = SoapMapper.requerido(request.vehiculo);
        RegistrarVehiculoResponse r = new RegistrarVehiculoResponse();
        r.vehiculo = SoapMapper.vehiculo(gestionService.registrar(
                SoapMapper.datos(x, marcaService.idPorNombre(x.marca)), Origen.IMPORTADORA));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "ActualizarVehiculoRequest")
    @ResponsePayload
    public ActualizarVehiculoResponse actualizar(@RequestPayload ActualizarVehiculoRequest request) {
        long id = SoapMapper.id(request.id);
        VehiculoEntradaSoap x = SoapMapper.requerido(request.vehiculo);
        ActualizarVehiculoResponse r = new ActualizarVehiculoResponse();
        r.vehiculo = SoapMapper.vehiculo(gestionService.actualizar(id, SoapMapper.datos(x, marcaService.idPorNombre(x.marca))));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "EliminarVehiculoRequest")
    @ResponsePayload
    public EliminarVehiculoResponse eliminar(@RequestPayload EliminarVehiculoRequest request) {
        long id = SoapMapper.id(request.id);
        gestionService.eliminar(id);
        EliminarVehiculoResponse r = new EliminarVehiculoResponse();
        r.eliminado = true;
        r.mensaje = "Vehículo " + id + " eliminado.";
        return r;
    }
}
