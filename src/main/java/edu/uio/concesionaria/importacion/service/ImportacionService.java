package edu.uio.concesionaria.importacion.service;

import edu.uio.concesionaria.importacion.importador.ImportadorTabla;
import edu.uio.concesionaria.importacion.model.Importacion;
import edu.uio.concesionaria.importacion.model.ResumenImportacion;
import edu.uio.concesionaria.importacion.model.TablaImportable;
import edu.uio.concesionaria.shared.exception.DatosInvalidosException;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Capa de negocio de la carga masiva: recibe el archivo, lo deja en cola y permite
 * consultar el estado de cada importación mientras se procesa.
 *
 * Las importaciones se procesan de a una (un solo hilo) para no competir entre ellas por
 * la base de datos; las que llegan mientras tanto quedan "en cola".
 */
@Service
public class ImportacionService {

    private static final int HISTORIAL_MAXIMO = 30;
    /** Tamaño máximo del CSV (el archivo más grande de datos-csv pesa 18 MB). */
    public static final long TAMANO_MAXIMO = 60L * 1024 * 1024;

    private final Map<String, ImportadorTabla<?>> importadores = new LinkedHashMap<>();
    private final EjecutorImportacion ejecutor;
    private final Map<String, Importacion> importaciones = Collections.synchronizedMap(new LinkedHashMap<>());
    private final ExecutorService hilo = Executors.newSingleThreadExecutor(tarea -> {
        Thread t = new Thread(tarea, "importacion-csv");
        t.setDaemon(true);
        return t;
    });

    public ImportacionService(List<ImportadorTabla<?>> importadores, EjecutorImportacion ejecutor) {
        importadores.forEach(i -> this.importadores.put(i.tabla(), i));
        this.ejecutor = ejecutor;
    }

    public List<TablaImportable> tablas() {
        return importadores.values().stream().map(ImportadorTabla::definicion).toList();
    }

    /**
     * Guarda el archivo en un temporal y pone la importación en cola.
     *
     * @throws DatosInvalidosException si la tabla no existe o el archivo no es un CSV con contenido
     */
    public ResumenImportacion iniciar(String tabla, String nombreArchivo, long tamano, InputStream contenido,
                                      String usuario) throws IOException {
        ImportadorTabla<?> importador = importadores.get(tabla == null ? "" : tabla.trim().toLowerCase(Locale.ROOT));
        if (importador == null) {
            throw new DatosInvalidosException("Seleccione una tabla válida: " + String.join(", ", importadores.keySet()) + ".");
        }
        String nombre = nombreArchivo == null || nombreArchivo.isBlank() ? "archivo.csv" : Path.of(nombreArchivo).getFileName().toString();
        if (!nombre.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new DatosInvalidosException("El archivo \"" + nombre + "\" no es un CSV (debe terminar en .csv).");
        }
        if (tamano <= 0) {
            throw new DatosInvalidosException("El archivo \"" + nombre + "\" está vacío.");
        }
        if (tamano > TAMANO_MAXIMO) {
            throw new DatosInvalidosException("El archivo \"" + nombre + "\" supera el máximo de 60 MB.");
        }
        Path temporal = Files.createTempFile("concesionaria-csv-", ".csv");
        Files.copy(contenido, temporal, StandardCopyOption.REPLACE_EXISTING);

        Importacion importacion = new Importacion(UUID.randomUUID().toString(), importador.tabla(), nombre, tamano, usuario);
        guardar(importacion);
        hilo.submit(() -> {
            try {
                ejecutor.ejecutar(importacion, temporal, importador);
            } finally {
                try {
                    Files.deleteIfExists(temporal);
                } catch (IOException ignorada) {
                    // el sistema operativo limpia la carpeta temporal
                }
            }
        });
        return importacion.resumen(false);
    }

    public Optional<ResumenImportacion> consultar(String id) {
        return Optional.ofNullable(importaciones.get(id)).map(i -> i.resumen(true));
    }

    /** Importaciones recientes, la más nueva primero (sin el detalle de errores). */
    public List<ResumenImportacion> recientes() {
        List<Importacion> copia;
        synchronized (importaciones) {
            copia = new ArrayList<>(importaciones.values());
        }
        Collections.reverse(copia);
        return copia.stream().map(i -> i.resumen(false)).toList();
    }

    private void guardar(Importacion importacion) {
        synchronized (importaciones) {
            importaciones.put(importacion.getId(), importacion);
            var iterador = importaciones.values().iterator();
            while (importaciones.size() > HISTORIAL_MAXIMO && iterador.hasNext()) {
                Importacion vieja = iterador.next();
                if (vieja.getEstado().terminada()) {
                    iterador.remove();
                }
            }
        }
    }

    @PreDestroy
    void detener() {
        hilo.shutdownNow();
    }
}
