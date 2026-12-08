package cl.duoc.sonidovivo.dto;

import cl.duoc.sonidovivo.model.EstadoPedido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CambioEstadoRequest(
        @Schema(example = "Enviado", description = "En preparación | Enviado | Entregado | Cancelado")
        @NotNull(message = "El estado es obligatorio")
        EstadoPedido estado,

        @Schema(example = "STK-987654321", nullable = true,
                description = "Opcional. Número de seguimiento del courier al pasar un despacho a Enviado. Si se omite, el servidor genera uno.")
        @Size(max = 30, message = "El código de seguimiento admite hasta 30 caracteres")
        String codigoSeguimiento
) { }
