package cl.duoc.sonidovivo.service;

import cl.duoc.sonidovivo.dto.ProductoResponse;
import cl.duoc.sonidovivo.dto.ReporteVentasResponse;
import cl.duoc.sonidovivo.dto.ReporteVentasResponse.PorDia;
import cl.duoc.sonidovivo.dto.ReporteVentasResponse.PorEstado;
import cl.duoc.sonidovivo.dto.ReporteVentasResponse.ProductoVendido;
import cl.duoc.sonidovivo.exception.SolicitudInvalidaException;
import cl.duoc.sonidovivo.model.DetallePedido;
import cl.duoc.sonidovivo.model.EstadoPedido;
import cl.duoc.sonidovivo.model.Pedido;
import cl.duoc.sonidovivo.repository.PedidoRepository;
import cl.duoc.sonidovivo.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

// Reportes del panel calculados con los datos de la base (nada de arreglos fijos):
// ventas por período y productAs con stock crítico.
@Service
public class ReporteService {

    // Mismo umbral que usa el frontend en "Stock crítico": 3 unidades o menos.
    public static final int UMBRAL_CRITICO = 3;

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final int DIAS_POR_DEFECTO = 30;
    private static final int TOP_PRODUCTOS = 5;

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    public ReporteService(PedidoRepository pedidoRepository, ProductoRepository productoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }

    // Sin fechas: últimos 30 días. Los cancelados cuentan en porEstado, pero no suman a las ventas.
    @Transactional(readOnly = true)
    public ReporteVentasResponse ventas(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta != null ? hasta : LocalDate.now(ZONA);
        LocalDate inicio = desde != null ? desde : fin.minusDays(DIAS_POR_DEFECTO - 1);
        if (inicio.isAfter(fin)) {
            throw new SolicitudInvalidaException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        if (ChronoUnit.DAYS.between(inicio, fin) > 366) {
            throw new SolicitudInvalidaException("El período máximo del reporte es de un año");
        }

        List<Pedido> pedidos = pedidoRepository.findByFechaBetweenOrderByFechaAscIdAsc(inicio, fin);
        List<Pedido> validos = pedidos.stream()
                .filter(p -> p.getEstado() != EstadoPedido.CANCELADO)
                .toList();

        long totalVentas = sumar(validos);
        long ticketPromedio = validos.isEmpty() ? 0 : totalVentas / validos.size();

        List<PorEstado> porEstado = Arrays.stream(EstadoPedido.values())
                .map(estado -> {
                    List<Pedido> delEstado = pedidos.stream().filter(p -> p.getEstado() == estado).toList();
                    return new PorEstado(estado, delEstado.size(), sumar(delEstado));
                })
                .toList();

        Map<LocalDate, List<Pedido>> porFecha = validos.stream()
                .collect(Collectors.groupingBy(Pedido::getFecha, TreeMap::new, Collectors.toList()));
        List<PorDia> porDia = porFecha.entrySet().stream()
                .map(e -> new PorDia(e.getKey(), e.getValue().size(), sumar(e.getValue())))
                .toList();

        // El detalle guarda código, nombre y precio del momento de la compra.
        Map<String, ProductoVendido> acumulado = new HashMap<>();
        for (Pedido p : validos) {
            for (DetallePedido d : p.getDetalles()) {
                acumulado.merge(d.getCodigo(),
                        new ProductoVendido(d.getCodigo(), d.getNombre(), d.getCantidad(), d.getSubtotal()),
                        (a, b) -> new ProductoVendido(a.codigo(), a.nombre(), a.unidades() + b.unidades(), a.monto() + b.monto()));
            }
        }
        List<ProductoVendido> masVendidos = acumulado.values().stream()
                .sorted(Comparator.comparingInt(ProductoVendido::unidades).reversed()
                        .thenComparing(ProductoVendido::codigo))
                .limit(TOP_PRODUCTOS)
                .toList();

        return new ReporteVentasResponse(inicio, fin, pedidos.size(), validos.size(),
                totalVentas, ticketPromedio, porEstado, porDia, masVendidos);
    }

    // Productos activos con stock menor o igual al umbral, consultados directo en la base.
    @Transactional(readOnly = true)
    public List<ProductoResponse> stockCritico(Integer umbral) {
        int limite = umbral != null ? umbral : UMBRAL_CRITICO;
        if (limite < 0 || limite > 1000) {
            throw new SolicitudInvalidaException("El umbral debe estar entre 0 y 1000");
        }
        return productoRepository.findByActivoTrueAndStockLessThanEqualOrderByStockAscCodigoAsc(limite).stream()
                .map(ProductoResponse::desde)
                .toList();
    }

    private static long sumar(List<Pedido> pedidos) {
        return pedidos.stream().mapToLong(Pedido::getTotal).sum();
    }
}
