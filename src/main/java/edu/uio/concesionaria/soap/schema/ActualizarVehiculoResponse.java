package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ActualizarVehiculoResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ActualizarVehiculoResponse")
@XmlType(name = "", propOrder = {"vehiculo"})
public class ActualizarVehiculoResponse {
    public VehiculoSoap vehiculo;
}
