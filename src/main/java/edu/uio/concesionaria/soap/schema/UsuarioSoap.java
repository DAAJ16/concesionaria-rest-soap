package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento/tipo XML "Usuario" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Usuario", propOrder = {"username", "nombre", "rol", "cedula"})
public class UsuarioSoap {
    public String username;
    public String nombre;
    public String rol;
    public String cedula;
}
