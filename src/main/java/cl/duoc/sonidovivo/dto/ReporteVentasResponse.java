package cl.duoc.sonidovivo.dto;

import cl.duoc.sonidovivo.model.EstadoPedido;

import java.time.LocalDate;
import java.util.List;

// Reporte de ventas de un período, calculado con los pedidos guardados en la base.
// Los montos excluyen los pedidos cancelados; porEstado los muestra todos.
public record ReporteVentasResponse(
        LocalDate desde,
        LocalDate hasta,
        int pedidos,
        int pedidosValidos,
        long totalVentas,
        long ticketPromedio,
        List<PorEstado> porEstado,
        List<PorDia> porDia,
        List<ProductoVendido> masVendidos
) {
    public record PorEstado(EstadoPedido estado, int pedidos, long monto) { }

    public record PorDia(LocalDate fecha, int pedidos, long monto) { }

    public record ProductoVendido(String codigo, String nombre, int unidades, long monto) { }
}