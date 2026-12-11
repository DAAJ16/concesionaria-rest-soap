package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "ConsultarImportacionRequest" del contrato SOAP (carga masiva de archivos CSV). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ConsultarImportacionRequest")
@XmlType(name = "", propOrder = {"id"})
public class ConsultarImportacionRequest {
    public String id;
}
