package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "RegistrarUsuarioRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "RegistrarUsuarioRequest")
@XmlType(name = "", propOrder = {"username", "password", "nombre", "cedula"})
public class RegistrarUsuarioRequest {
    public String username;
    public String password;
    public String nombre;
    public String cedula;
}
