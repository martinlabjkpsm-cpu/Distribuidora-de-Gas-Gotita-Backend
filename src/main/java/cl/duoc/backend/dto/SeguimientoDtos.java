package cl.duoc.backend.dto;

import cl.duoc.backend.modelo.EstadoPedido;
import cl.duoc.backend.modelo.UbicacionRepartidor;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;


public final class SeguimientoDtos {

    private SeguimientoDtos() {
    }

    
    public record UbicacionRequest(
            @Schema(example = "-36.6066") @NotNull(message = "La latitud es obligatoria")
            @DecimalMin(value = "-90", message = "Latitud inválida") @DecimalMax(value = "90", message = "Latitud inválida") BigDecimal latitud,
            @Schema(example = "-72.1034") @NotNull(message = "La longitud es obligatoria")
            @DecimalMin(value = "-180", message = "Longitud inválida") @DecimalMax(value = "180", message = "Longitud inválida") BigDecimal longitud) {
    }

    public record UbicacionResponse(BigDecimal latitud, BigDecimal longitud, LocalDateTime fechaHora) {
        public static UbicacionResponse de(UbicacionRepartidor u) {
            return new UbicacionResponse(u.getLatitud(), u.getLongitud(), u.getFechaHora());
        }
    }

    
    public record SeguimientoResponse(Integer pedidoId, String codigo, EstadoPedido estado, String direccion,
                                      BigDecimal latitudEntrega, BigDecimal longitudEntrega,
                                      String repartidorNombre, UbicacionResponse ubicacionRepartidor) {
    }
}