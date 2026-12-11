package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Tipo XML "TablaImportacion": tabla que acepta carga masiva y las columnas de su CSV. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "TablaImportacion", propOrder = {"nombre", "descripcion", "columna", "opcional", "ignorada"})
public class TablaImportacionSoap {
    public String nombre;
    public String descripcion;
    public List<String> columna = new ArrayList<>();
    public List<String> opcional = new ArrayList<>();
    public List<String> ignorada = new ArrayList<>();
}
