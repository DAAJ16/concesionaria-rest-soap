package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "ConsultarUsuarioResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ConsultarUsuarioResponse")
@XmlType(name = "", propOrder = {"usuario"})
public class ConsultarUsuarioResponse {
    public UsuarioSoap usuario;
}
