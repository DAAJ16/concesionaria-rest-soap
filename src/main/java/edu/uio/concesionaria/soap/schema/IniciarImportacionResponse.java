package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "IniciarImportacionResponse" del contrato SOAP (carga masiva de archivos CSV). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "IniciarImportacionResponse")
@XmlType(name = "", propOrder = {"importacion"})
public class IniciarImportacionResponse {
    public ImportacionSoap importacion;
}
