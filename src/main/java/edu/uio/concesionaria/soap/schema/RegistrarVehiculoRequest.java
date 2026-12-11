package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "RegistrarVehiculoRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "RegistrarVehiculoRequest")
@XmlType(name = "", propOrder = {"vehiculo"})
public class RegistrarVehiculoRequest {
    public VehiculoEntradaSoap vehiculo;
}
