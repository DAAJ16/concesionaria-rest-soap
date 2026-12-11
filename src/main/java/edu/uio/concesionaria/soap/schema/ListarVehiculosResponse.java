package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Elemento XML "ListarVehiculosResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ListarVehiculosResponse")
@XmlType(name = "", propOrder = {"total", "vehiculo"})
public class ListarVehiculosResponse {
    public long total;
    public List<VehiculoSoap> vehiculo = new ArrayList<>();
}
