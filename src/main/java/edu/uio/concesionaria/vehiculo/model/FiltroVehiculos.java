package edu.uio.concesionaria.vehiculo.model;

/** Filtros del listado paginado: texto (VIN, placa o modelo), marca, estado, página y tamaño. */
public record FiltroVehiculos(String buscar, Long marcaId, String estado, int pagina, int tamano) {
}
