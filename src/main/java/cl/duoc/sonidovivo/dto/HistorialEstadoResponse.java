package cl.duoc.sonidovivo.dto;

import cl.duoc.sonidovivo.model.EstadoPedido;
import cl.duoc.sonidovivo.model.HistorialEstado;

import java.time.LocalDateTime;

// Un paso del seguimiento del pedido: estado, cuándo cambió y qué rol lo cambió.
public record HistorialEstadoResponse(
        EstadoPedido estado,
        LocalDateTime fecha,
        String responsable
) {
    public static HistorialEstadoResponse desde(HistorialEstado h) {
        return new HistorialEstadoResponse(h.getEstado(), h.getFecha(), h.getResponsable());
    }
}
