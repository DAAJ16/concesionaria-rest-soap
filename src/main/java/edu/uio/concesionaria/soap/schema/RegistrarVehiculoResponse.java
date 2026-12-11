package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "RegistrarVehiculoResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "RegistrarVehiculoResponse")
@XmlType(name = "", propOrder = {"vehiculo"})
public class RegistrarVehiculoResponse {
    public VehiculoSoap vehiculo;
}
