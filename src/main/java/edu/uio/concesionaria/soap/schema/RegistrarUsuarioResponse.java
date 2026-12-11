package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "RegistrarUsuarioResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "RegistrarUsuarioResponse")
@XmlType(name = "", propOrder = {"usuario"})
public class RegistrarUsuarioResponse {
    public UsuarioSoap usuario;
}
