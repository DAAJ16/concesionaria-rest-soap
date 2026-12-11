package edu.uio.concesionaria.vehiculo.model;

/** Por dónde llegó el vehículo (columna origen). */
public enum Origen {
    /** Registrado en el front principal de la concesionaria (REST). */
    CONCESIONARIA,
    /** Enviado por el sistema externo RutaAndina Importaciones (SOAP). */
    IMPORTADORA,
    /** Cargado desde un archivo CSV. */
    CARGA_CSV
}
