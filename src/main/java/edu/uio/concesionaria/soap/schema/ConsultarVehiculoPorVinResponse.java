package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ConsultarVehiculoPorVinResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ConsultarVehiculoPorVinResponse")
@XmlType(name = "", propOrder = {"vehiculo"})
public class ConsultarVehiculoPorVinResponse {
    public VehiculoSoap vehiculo;
}
