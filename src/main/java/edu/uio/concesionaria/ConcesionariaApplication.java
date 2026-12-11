package edu.uio.concesionaria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Kilómetro Cero · Concesionaria.
 *
 * Capas: controller (REST) y soap.endpoint (SOAP) → service (interfaces) → repository (JDBC) → PostgreSQL.
 *  - El front principal (Angular, carpeta frontend/) usa solo REST con JWT.
 *  - El simulador de RutaAndina Importaciones (carpeta simulador/) usa solo SOAP.
 * REST y SOAP llaman exactamente a los mismos servicios: las reglas no se duplican.
 */
@SpringBootApplication
public class ConcesionariaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConcesionariaApplication.class, args);
    }
}
