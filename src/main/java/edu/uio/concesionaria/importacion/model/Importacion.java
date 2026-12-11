package edu.uio.concesionaria.importacion.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Una carga de archivo CSV en curso o terminada.
 *
 * La actualiza el hilo que procesa el archivo y la lee el controlador cada vez que el
 * frontend consulta el estado, por eso sus contadores son atómicos y los métodos que
 * tocan listas o mapas están sincronizados.
 */
public class Importacion {

    /** Máximo de errores detallados que se guardan (los contadores siguen contando todos). */
    public static final int LIMITE_DETALLE = 1000;

    private final String id;
    private final String tabla;
    private final String archivo;
    private final long tamanoBytes;
    private final String usuario;
    private final Instant creadaEn = Instant.now();

    private volatile EstadoImportacion estado = EstadoImportacion.EN_COLA;
    private volatile String mensaje = "En cola, esperando que termine otra importación.";
    private volatile long totalRegistros;
    private volatile Instant iniciadaEn;
    private volatile Instant finalizadaEn;
    private volatile long inicioNanos;
    private volatile long finNanos;

    private final AtomicLong procesados = new AtomicLong();
    private final AtomicLong insertados = new AtomicLong();
    private final Map<TipoError, Long> erroresPorTipo = new EnumMap<>(TipoError.class);
    private final Map<TipoError, ErrorFila> primerErrorPorTipo = new EnumMap<>(TipoError.class);
    private final List<ErrorFila> detalle = new ArrayList<>();
    private long errores;

    public Importacion(String id, String tabla, String archivo, long tamanoBytes, String usuario) {
        this.id = id;
        this.tabla = tabla;
        this.archivo = archivo;
        this.tamanoBytes = tamanoBytes;
        this.usuario = usuario;
    }

    public String getId() {
        return id;
    }

    public EstadoImportacion getEstado() {
        return estado;
    }

    public void iniciar(long total) {
        this.totalRegistros = total;
        this.iniciadaEn = Instant.now();
        this.inicioNanos = System.nanoTime();
        this.estado = EstadoImportacion.PROCESANDO;
        this.mensaje = "Importando registros.";
    }

    public void sumarProcesado() {
        procesados.incrementAndGet();
    }

    public void sumarInsertados(long cantidad) {
        insertados.addAndGet(cantidad);
    }

    public synchronized void registrarError(long fila, TipoError tipo, String motivo) {
        ErrorFila error = new ErrorFila(fila, tipo, motivo);
        errores++;
        erroresPorTipo.merge(tipo, 1L, Long::sum);
        primerErrorPorTipo.putIfAbsent(tipo, error);
        if (detalle.size() < LIMITE_DETALLE) {
            detalle.add(error);
        }
    }

    /** Termina la importación; si no se indica un fallo, el estado depende de si hubo errores. */
    public synchronized void finalizar(String mensajeFallo) {
        if (inicioNanos == 0) {
            inicioNanos = System.nanoTime();
            iniciadaEn = Instant.now();
        }
        finNanos = System.nanoTime();
        finalizadaEn = Instant.now();
        if (mensajeFallo != null) {
            estado = EstadoImportacion.FALLIDA;
            mensaje = mensajeFallo;
        } else if (errores == 0) {
            estado = EstadoImportacion.COMPLETADA;
            mensaje = "Importación completada sin errores.";
        } else {
            estado = EstadoImportacion.COMPLETADA_CON_ERRORES;
            mensaje = "Importación completada; " + errores + " registro(s) no se ingresaron.";
        }
    }

    public synchronized ResumenImportacion resumen(boolean conDetalle) {
        long duracionNanos = inicioNanos == 0 ? 0
                : (finNanos != 0 ? finNanos : System.nanoTime()) - inicioNanos;
        long duracionMs = duracionNanos / 1_000_000;
        long ok = insertados.get();
        double porSegundo = duracionNanos > 0 ? ok / (duracionNanos / 1_000_000_000.0) : 0;
        long hechos = procesados.get();
        int porcentaje;
        if (estado.terminada()) {
            porcentaje = 100;
        } else if (totalRegistros > 0) {
            porcentaje = (int) Math.min(99, hechos * 100 / totalRegistros);
        } else {
            porcentaje = 0;
        }
        return new ResumenImportacion(id, tabla, archivo, tamanoBytes, usuario, estado, mensaje,
                totalRegistros, hechos, ok, errores,
                new EnumMap<>(erroresPorTipo), new EnumMap<>(primerErrorPorTipo),
                porcentaje, duracionMs, Math.round(porSegundo * 10) / 10.0,
                creadaEn, iniciadaEn, finalizadaEn,
                conDetalle ? ordenadoPorFila() : List.of(), LIMITE_DETALLE);
    }

    /** Los errores de base de datos se detectan al insertar el lote; se ordenan por fila para mostrarlos. */
    private List<ErrorFila> ordenadoPorFila() {
        List<ErrorFila> copia = new ArrayList<>(detalle);
        copia.sort(java.util.Comparator.comparingLong(ErrorFila::fila));
        return copia;
    }
}
