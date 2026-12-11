package edu.uio.concesionaria.importacion.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Estado y estadísticas de una importación, tal como se envían al frontend.
 * Todos los valores salen del procesamiento real del archivo.
 */
public record ResumenImportacion(
        String id,
        String tabla,
        String archivo,
        long tamanoBytes,
        String usuario,
        EstadoImportacion estado,
        String mensaje,
        long totalRegistros,
        long procesados,
        long insertados,
        long errores,
        Map<TipoError, Long> erroresPorTipo,
        Map<TipoError, ErrorFila> primerErrorPorTipo,
        int porcentaje,
        long duracionMs,
        double registrosPorSegundo,
        Instant creadaEn,
        Instant iniciadaEn,
        Instant finalizadaEn,
        List<ErrorFila> detalleErrores,
        int detalleLimite) {
}
