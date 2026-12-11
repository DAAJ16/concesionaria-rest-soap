package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "ConsultarUsuarioRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ConsultarUsuarioRequest")
@XmlType(name = "", propOrder = {"username"})
public class ConsultarUsuarioRequest {
    public String username;
}
