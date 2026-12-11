package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ActualizarVehiculoRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ActualizarVehiculoRequest")
@XmlType(name = "", propOrder = {"id", "vehiculo"})
public class ActualizarVehiculoRequest {
    public Long id;
    public VehiculoEntradaSoap vehiculo;
}
