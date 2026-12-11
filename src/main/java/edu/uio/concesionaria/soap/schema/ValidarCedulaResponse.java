package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "ValidarCedulaResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ValidarCedulaResponse")
@XmlType(name = "", propOrder = {"valida", "mensaje"})
public class ValidarCedulaResponse {
    public boolean valida;
    public String mensaje;
}
