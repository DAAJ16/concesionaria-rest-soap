package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ListarVehiculosRequest" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ListarVehiculosRequest")
@XmlType(name = "", propOrder = {"pagina", "tamano"})
public class ListarVehiculosRequest {
    public Integer pagina;
    public Integer tamano;
}
