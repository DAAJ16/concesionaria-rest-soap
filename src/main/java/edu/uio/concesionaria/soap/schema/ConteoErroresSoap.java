package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Tipo XML "ConteoErrores": cuántas filas fallaron por un tipo de error y cuál fue la primera. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ConteoErrores", propOrder = {"tipo", "cantidad", "primerError"})
public class ConteoErroresSoap {
    public String tipo;
    public long cantidad;
    public ErrorFilaSoap primerError;
}
