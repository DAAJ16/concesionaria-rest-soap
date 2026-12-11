package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Elemento XML "ListarTablasImportacionResponse" del contrato SOAP (carga masiva de archivos CSV). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "ListarTablasImportacionResponse")
@XmlType(name = "", propOrder = {"tabla"})
public class ListarTablasImportacionResponse {
    public List<TablaImportacionSoap> tabla = new ArrayList<>();
}
