package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Tipo XML "Marca". */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Marca", propOrder = {"id", "nombre", "paisOrigen"})
public class MarcaSoap {
    public Long id;
    public String nombre;
    public String paisOrigen;
}
