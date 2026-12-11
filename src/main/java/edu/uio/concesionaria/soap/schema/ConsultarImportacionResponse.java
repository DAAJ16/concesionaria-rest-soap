package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ConsultarImportacionResponse" del contrato SOAP (carga masiva de archivos CSV). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ConsultarImportacionResponse")
@XmlType(name = "", propOrder = {"importacion"})
public class ConsultarImportacionResponse {
    public ImportacionSoap importacion;
}
