package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.math.BigDecimal;

/** Tipo XML "Vehiculo": vehículo de la concesionaria. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Vehiculo", propOrder = {"id", "vin", "placa", "marca", "modelo", "anio", "color", "kilometraje", "precio", "fechaIngreso", "estado", "origen"})
public class VehiculoSoap {
    public Long id;
    public String vin;
    public String placa;
    public String marca;
    public String modelo;
    public Integer anio;
    public String color;
    public Integer kilometraje;
    public BigDecimal precio;
    /** AAAA-MM-DD (ISO 8601), igual que xs:date. */
    public String fechaIngreso;
    public String estado;
    public String origen;
}
