package edu.uio.concesionaria.soap.endpoint;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.soap.config.SoapConfig;
import edu.uio.concesionaria.soap.schema.*;
import edu.uio.concesionaria.usuario.model.RegistroUsuario;
import edu.uio.concesionaria.usuario.service.RegistroUsuarioService;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

/** Endpoint SOAP de usuarios: validación de cédula, registro y consulta de cuentas. */
@Endpoint
public class UsuarioSoapEndpoint {

    private static final String NS = SoapConfig.NAMESPACE;

    private final RegistroUsuarioService registroService;

    public UsuarioSoapEndpoint(RegistroUsuarioService registroService) {
        this.registroService = registroService;
    }

    @PayloadRoot(namespace = NS, localPart = "ValidarCedulaRequest")
    @ResponsePayload
    public ValidarCedulaResponse validarCedula(@RequestPayload ValidarCedulaRequest request) {
        ValidarCedulaResponse r = new ValidarCedulaResponse();
        try {
            registroService.validarCedulaDisponible(request.cedula);
            r.valida = true;
            r.mensaje = "Cédula válida";
        } catch (DatosInvalidosException | DatosDuplicadosException e) {
            r.valida = false;
            r.mensaje = e.getMessage();
        }
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "RegistrarUsuarioRequest")
    @ResponsePayload
    public RegistrarUsuarioResponse registrar(@RequestPayload RegistrarUsuarioRequest request) {
        RegistrarUsuarioResponse r = new RegistrarUsuarioResponse();
        r.usuario = SoapMapper.usuario(registroService.registrar(
                new RegistroUsuario(request.username, request.password, request.nombre, request.cedula)));
        return r;
    }

    @PayloadRoot(namespace = NS, localPart = "ConsultarUsuarioRequest")
    @ResponsePayload
    public ConsultarUsuarioResponse consultar(@RequestPayload ConsultarUsuarioRequest request) {
        ConsultarUsuarioResponse r = new ConsultarUsuarioResponse();
        r.usuario = SoapMapper.usuario(registroService.consultar(request.username));
        return r;
    }
}
