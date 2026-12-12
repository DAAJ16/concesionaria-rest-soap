import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Imprime N hashes BCrypt (coste 10) de la clave de demostración, uno por línea.
 * Cada hash lleva su propia sal aleatoria, así que no hay dos iguales.
 * Lo llama generar_csv.py para la columna password_hash de usuarios_*.csv:
 *
 *     java -cp spring-security-crypto.jar;commons-logging.jar HashesBcrypt.java 5000
 */
public class HashesBcrypt {

    public static void main(String[] args) throws Exception {
        int cantidad = Integer.parseInt(args[0]);
        String clave = args.length > 1 ? args[1] : "Concesionaria2026";
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(10);
        List<String> hashes = IntStream.range(0, cantidad).parallel()
                .mapToObj(i -> bcrypt.encode(clave))
                .toList();
        try (BufferedWriter salida = new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.US_ASCII))) {
            for (String hash : hashes) {
                salida.write(hash);
                salida.newLine();
            }
        }
    }
}
