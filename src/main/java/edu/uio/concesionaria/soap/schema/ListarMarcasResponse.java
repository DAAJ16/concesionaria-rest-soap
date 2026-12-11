package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Elemento XML "ListarMarcasResponse" del contrato SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ListarMarcasResponse")
@XmlType(name = "", propOrder = {"marca"})
public class ListarMarcasResponse {
    public List<MarcaSoap> marca = new ArrayList<>();
}
