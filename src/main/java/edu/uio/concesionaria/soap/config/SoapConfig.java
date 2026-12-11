package edu.uio.concesionaria.soap.config;

import edu.uio.concesionaria.shared.exception.DatosDuplicadosException;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import edu.uio.concesionaria.shared.exception.RecursoNoEncontradoException;
import edu.uio.concesionaria.shared.exception.ReglaNegocioException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.soap.server.endpoint.SoapFaultDefinition;
import org.springframework.ws.soap.server.endpoint.SoapFaultMappingExceptionResolver;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import java.util.Properties;

/**
 * Configuración SOAP. Spring Boot registra el MessageDispatcherServlet en /ws
 * (spring.webservices.path). Aquí se publica el WSDL y el mapeo de errores a SOAP Faults.
 */
@Configuration
public class SoapConfig {

    public static final String NAMESPACE = "http://uio.edu/concesionaria/soap";

    @Bean
    public XsdSchema concesionariaSchema() {
        return new SimpleXsdSchema(new ClassPathResource("soap/concesionaria.xsd"));
    }

    /** WSDL generado a partir del XSD: GET /ws/concesionaria.wsdl */
    @Bean(name = "concesionaria")
    public DefaultWsdl11Definition concesionaria(XsdSchema concesionariaSchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("ConcesionariaPort");
        wsdl.setServiceName("ConcesionariaService");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace(NAMESPACE);
        wsdl.setSchema(concesionariaSchema);
        return wsdl;
    }

    /**
     * Las mismas excepciones de negocio que REST traduce a 400/404/409 se convierten
     * aquí en SOAP Faults de tipo Client con el mismo mensaje; lo inesperado es Server.
     */
    @Bean
    public SoapFaultMappingExceptionResolver soapExceptionResolver() {
        SoapFaultMappingExceptionResolver resolver = new SoapFaultMappingExceptionResolver();
        Properties mapeo = new Properties();
        mapeo.setProperty(DatosInvalidosException.class.getName(), SoapFaultDefinition.CLIENT.toString());
        mapeo.setProperty(DatosDuplicadosException.class.getName(), SoapFaultDefinition.CLIENT.toString());
        mapeo.setProperty(RecursoNoEncontradoException.class.getName(), SoapFaultDefinition.CLIENT.toString());
        mapeo.setProperty(ReglaNegocioException.class.getName(), SoapFaultDefinition.CLIENT.toString());
        resolver.setExceptionMappings(mapeo);
        SoapFaultDefinition porDefecto = new SoapFaultDefinition();
        porDefecto.setFaultCode(SoapFaultDefinition.SERVER);
        porDefecto.setFaultStringOrReason("Error interno del servidor");
        resolver.setDefaultFault(porDefecto);
        resolver.setOrder(1);
        return resolver;
    }
}
