package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Elemento XML "ListarImportacionesResponse" del contrato SOAP (carga masiva de archivos CSV). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ListarImportacionesResponse")
@XmlType(name = "", propOrder = {"importacion"})
public class ListarImportacionesResponse {
    public List<ImportacionSoap> importacion = new ArrayList<>();
}
