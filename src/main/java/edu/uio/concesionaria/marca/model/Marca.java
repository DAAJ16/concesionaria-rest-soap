package edu.uio.concesionaria.marca.model;

/** Fila de la tabla marca: catálogo relacionado con vehiculo (1 marca → N vehículos). */
public record Marca(long id, String nombre, String paisOrigen) {
}
