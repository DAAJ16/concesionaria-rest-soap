package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ConsultarVehiculoPorVinRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ConsultarVehiculoPorVinRequest")
@XmlType(name = "", propOrder = {"vin"})
public class ConsultarVehiculoPorVinRequest {
    public String vin;
}
