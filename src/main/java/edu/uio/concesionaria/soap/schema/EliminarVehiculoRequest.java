package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "EliminarVehiculoRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "EliminarVehiculoRequest")
@XmlType(name = "", propOrder = {"id"})
public class EliminarVehiculoRequest {
    public Long id;
}
