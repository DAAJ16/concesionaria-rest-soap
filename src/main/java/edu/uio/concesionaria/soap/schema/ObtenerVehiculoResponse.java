package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ObtenerVehiculoResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ObtenerVehiculoResponse")
@XmlType(name = "", propOrder = {"vehiculo"})
public class ObtenerVehiculoResponse {
    public VehiculoSoap vehiculo;
}
