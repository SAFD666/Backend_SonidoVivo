package cl.duoc.sonidovivo.dto;

import cl.duoc.sonidovivo.model.EstadoPedido;
import cl.duoc.sonidovivo.model.Pedido;

import java.time.LocalDate;
import java.util.List;

// Pedido con la estructura de pedidosIniciales del frontend, más usuarioId, metodoPago,
// código de seguimiento (solo despachos enviados) e historial de estados.
public record PedidoResponse(
        String id,
        LocalDate fecha,
        Long usuarioId,
        String clienteCorreo,
        String clienteNombre,
        String direccion,
        String telefono,
        String tipoEntrega,
        String metodoPago,
        EstadoPedido estado,
        int total,
        List<ItemPedidoResponse> items,
        String codigoSeguimiento,
        List<HistorialEstadoResponse> historial
) {
    public static PedidoResponse desde(Pedido p) {
        // Los pedidos de ejemplo se cargaron sin historial: se muestra su estado actual como único paso.
        List<HistorialEstadoResponse> historial = p.getHistorial().isEmpty()
                ? List.of(new HistorialEstadoResponse(p.getEstado(), p.getFecha().atStartOfDay(), "Registro inicial"))
                : p.getHistorial().stream().map(HistorialEstadoResponse::desde).toList();
        return new PedidoResponse(
                p.getCodigo(), p.getFecha(), p.getUsuario().getId(), p.getClienteCorreo(), p.getClienteNombre(),
                p.getDireccion(), p.getTelefono(), p.getTipoEntrega(), p.getMetodoPago(), p.getEstado(), p.getTotal(),
                p.getDetalles().stream().map(ItemPedidoResponse::desde).toList(),
                p.getCodigoSeguimiento(), historial);
    }
}
