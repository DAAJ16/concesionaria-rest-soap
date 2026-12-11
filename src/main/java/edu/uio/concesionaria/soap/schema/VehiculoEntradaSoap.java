package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;

/** Tipo XML "VehiculoEntrada": datos que envía el sistema externo (números y fecha como texto). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "VehiculoEntrada", propOrder = {"vin", "placa", "marca", "modelo", "anio", "color", "kilometraje", "precio", "fechaIngreso", "estado"})
public class VehiculoEntradaSoap {
    public String vin;
    public String placa;
    public String marca;
    public String modelo;
    public String anio;
    public String color;
    public String kilometraje;
    public String precio;
    public String fechaIngreso;
    public String estado;
}
