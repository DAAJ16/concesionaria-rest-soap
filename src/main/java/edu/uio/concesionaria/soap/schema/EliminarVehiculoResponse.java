package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "EliminarVehiculoResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "EliminarVehiculoResponse")
@XmlType(name = "", propOrder = {"eliminado", "mensaje"})
public class EliminarVehiculoResponse {
    public boolean eliminado;
    public String mensaje;
}
