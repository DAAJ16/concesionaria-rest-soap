package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Elemento XML "IniciarImportacionRequest" del contrato SOAP (carga masiva de archivos CSV). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "IniciarImportacionRequest")
@XmlType(name = "", propOrder = {"tabla", "nombreArchivo", "contenido"})
public class IniciarImportacionRequest {
    public String tabla;
    public String nombreArchivo;
    /** Bytes del archivo CSV; en el XML viajan en Base64 (xs:base64Binary). */
    public byte[] contenido;
}
