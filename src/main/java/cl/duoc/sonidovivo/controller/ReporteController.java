package cl.duoc.sonidovivo.controller;

import cl.duoc.sonidovivo.dto.ErrorResponse;
import cl.duoc.sonidovivo.dto.ProductoResponse;
import cl.duoc.sonidovivo.dto.ReporteVentasResponse;
import cl.duoc.sonidovivo.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reportes")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
@Tag(name = "6. Reportes", description = "Ventas por período y stock crítico calculados desde la base. Solo Administrador y Vendedor (Cliente: 403)")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/ventas")
    @Operation(summary = "Ventas por período",
            description = "Total vendido, ticket promedio, pedidos por estado, ventas por día y 5 productos más vendidos. "
                    + "Sin fechas: últimos 30 días. Los cancelados no suman. Pantalla: Admin → Reportes.")
    @ApiResponse(responseCode = "400", description = "Fechas inválidas o período mayor a un año",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "Rol sin permiso",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ReporteVentasResponse ventas(
            @Parameter(description = "Fecha inicial (yyyy-MM-dd)", example = "2026-11-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final, incluida (yyyy-MM-dd)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.ventas(desde, hasta);
    }

    @GetMapping("/stock-critico")
    @Operation(summary = "Stock crítico",
            description = "Productos activos con stock menor o igual al umbral (por defecto 3), del más urgente al menos. "
                    + "Pantallas: Admin → Stock crítico y alerta del panel.")
    @ApiResponse(responseCode = "400", description = "Umbral fuera de rango",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public List<ProductoResponse> stockCritico(
            @Parameter(description = "Unidades máximas para considerarlo crítico", example = "3")
            @RequestParam(required = false) Integer umbral) {
        return reporteService.stockCritico(umbral);
    }
}
