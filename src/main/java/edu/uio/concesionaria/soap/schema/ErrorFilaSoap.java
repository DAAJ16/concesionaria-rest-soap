package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Tipo XML "ErrorFila": fila del CSV que no se ingresó, con su tipo de error y motivo. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "ErrorFila", propOrder = {"fila", "tipo", "motivo"})
public class ErrorFilaSoap {
    public long fila;
    public String tipo;
    public String motivo;
}
