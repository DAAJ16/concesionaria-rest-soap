package edu.uio.concesionaria.soap.schema;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Tipo XML "Importacion": estado y estadísticas reales de una carga masiva. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Importacion", propOrder = {"id", "tabla", "archivo", "tamanoBytes", "usuario", "estado", "mensaje",
        "totalRegistros", "procesados", "insertados", "errores", "porcentaje", "duracionMs", "registrosPorSegundo",
        "creadaEn", "iniciadaEn", "finalizadaEn", "conteoErrores", "errorFila", "detalleLimite"})
public class ImportacionSoap {
    public String id;
    public String tabla;
    public String archivo;
    public long tamanoBytes;
    public String usuario;
    public String estado;
    public String mensaje;
    public long totalRegistros;
    public long procesados;
    public long insertados;
    public long errores;
    public int porcentaje;
    public long duracionMs;
    public double registrosPorSegundo;
    public String creadaEn;
    public String iniciadaEn;
    public String finalizadaEn;
    public List<ConteoErroresSoap> conteoErrores = new ArrayList<>();
    public List<ErrorFilaSoap> errorFila = new ArrayList<>();
    public int detalleLimite;
}
