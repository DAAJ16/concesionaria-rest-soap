package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "ValidarCedulaRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ValidarCedulaRequest")
@XmlType(name = "", propOrder = {"cedula"})
public class ValidarCedulaRequest {
    public String cedula;
}
