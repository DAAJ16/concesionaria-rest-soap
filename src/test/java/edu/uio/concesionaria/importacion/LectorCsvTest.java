package edu.uio.concesionaria.importacion;

import edu.uio.concesionaria.importacion.csv.CsvMalFormadoException;
import edu.uio.concesionaria.importacion.csv.LectorCsv;
import edu.uio.concesionaria.importacion.csv.RegistroCsv;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LectorCsvTest {

    @Test
    void leeComillasComasSaltosDeLineaYBom() throws IOException {
        String csv = "﻿nombre,apellido\r\n\"Juan, Carlos\",\"Vera \"\"El Grande\"\"\"\r\n\"Ana\nMaría\",Paz\n";
        try (LectorCsv lector = new LectorCsv(new StringReader(csv), ',')) {
            assertEquals(List.of("nombre", "apellido"), lector.siguiente().campos());
            RegistroCsv r2 = lector.siguiente();
            assertEquals(2, r2.fila());
            assertEquals(List.of("Juan, Carlos", "Vera \"El Grande\""), r2.campos());
            assertEquals(List.of("Ana\nMaría", "Paz"), lector.siguiente().campos());
            assertNull(lector.siguiente());
        }
    }

    @Test
    void detectaPuntoYComaYFilasVacias() throws IOException {
        assertEquals(';', LectorCsv.detectarSeparador("nombre;apellido;correo"));
        try (LectorCsv lector = new LectorCsv(new StringReader("a;b\n\n1;2\n"), ';')) {
            lector.siguiente();
            assertTrue(lector.siguiente().vacio());
            RegistroCsv r = lector.siguiente();
            assertEquals(3, r.fila());
            assertEquals(List.of("1", "2"), r.campos());
        }
    }

    @Test
    void textoTrasComillasEsErrorDeFilaYComillasSinCerrarDetienenElArchivo() throws IOException {
        try (LectorCsv lector = new LectorCsv(new StringReader("a,b\n\"x\"y,2\nok,3\n\"abierta,4\n"), ',')) {
            lector.siguiente();
            assertNotNull(lector.siguiente().problema());
            assertNull(lector.siguiente().problema());
            CsvMalFormadoException e = assertThrows(CsvMalFormadoException.class, lector::siguiente);
            assertEquals(4, e.getFila());
        }
    }
}
