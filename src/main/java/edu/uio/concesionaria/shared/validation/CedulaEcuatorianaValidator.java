package edu.uio.concesionaria.shared.validation;

import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Validación de cédulas de Ecuador (algoritmo módulo 10, Víctor Díaz De La Gasca, 2013):
 *  1. 10 dígitos.  2. Provincia 01-24.  3. Último dígito = verificador.
 *  4. Suma de dígitos en posición par.  5. Impares x 2 (si > 9 se resta 9).
 *  6-8. Decena superior - suma (10 -> 0).  9. Debe coincidir con el último dígito.
 */
@Component
public class CedulaEcuatorianaValidator implements IdentificacionValidator {

    @Override
    public Optional<String> motivoInvalidez(String documento) {
        String c = normalizar(documento);
        if (!c.matches("[0-9]{10}")) {
            return Optional.of("La cédula debe tener exactamente 10 dígitos numéricos.");
        }
        int region = Integer.parseInt(c.substring(0, 2));
        if (region < 1 || region > 24) {
            return Optional.of("La cédula no pertenece a ninguna región (provincia 01 a 24).");
        }
        int pares = 0;
        for (int i = 1; i <= 7; i += 2) {
            pares += c.charAt(i) - '0';
        }
        int impares = 0;
        for (int i = 0; i <= 8; i += 2) {
            int n = (c.charAt(i) - '0') * 2;
            impares += n > 9 ? n - 9 : n;
        }
        int suma = pares + impares;
        int verificador = (suma / 10 + 1) * 10 - suma;
        if (verificador == 10) {
            verificador = 0;
        }
        if (verificador != c.charAt(9) - '0') {
            return Optional.of("La cédula ingresada es incorrecta (el dígito verificador no coincide).");
        }
        return Optional.empty();
    }
}
