package cl.duoc.backend.controlador;

import cl.duoc.backend.dto.CatalogoDtos.ProductoResponse;
import cl.duoc.backend.dto.ReporteDtos.PagoResponse;
import cl.duoc.backend.dto.ReporteDtos.ResumenResponse;
import cl.duoc.backend.servicio.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Reportes", description = "Cobros, ítems críticos y reportes de distribución calculados en la base")
public class ReporteController {

    private final ReporteService reportes;

    public ReporteController(ReporteService reportes) {
        this.reportes = reportes;
    }

    @GetMapping("/pagos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Registro de cobros", description = "ADMINISTRADOR. Cobros guardados al confirmar la entrega. "
            + "Sin fechas: los de hoy. Fechas en formato AAAA-MM-DD.")
    @ApiResponse(responseCode = "200", description = "Lista de cobros, del más reciente al más antiguo")
    @ApiResponse(responseCode = "400", description = "'hasta' es anterior a 'desde'")
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR")
    public List<PagoResponse> pagos(
            @Parameter(example = "2026-12-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reportes.listarPagos(desde, hasta);
    }

    @GetMapping("/productos/criticos")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','OPERADOR')")
    @Operation(summary = "Ítems críticos", description = "ADMINISTRADOR u OPERADOR. Productos activos con "
            + ReporteService.LIMITE_CRITICO + " unidades o menos, de menor a mayor stock.")
    @ApiResponse(responseCode = "200", description = "Productos con stock bajo")
    @ApiResponse(responseCode = "401", description = "Sin token")
    @ApiResponse(responseCode = "403", description = "El rol no tiene permiso")
    public List<ProductoResponse> criticos() {
        return reportes.listarCriticos();
    }

    @GetMapping("/reportes/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Reporte de distribución", description = "ADMINISTRADOR. Pedidos por estado, total cobrado y "
            + "por método de pago, entregas por repartidor y cantidad de ítems críticos del período. Sin fechas: hoy.")
    @ApiResponse(responseCode = "200", description = "Resumen del período")
    @ApiResponse(responseCode = "400", description = "'hasta' es anterior a 'desde'")
    @ApiResponse(responseCode = "403", description = "El rol no es ADMINISTRADOR")
    public ResumenResponse resumen(
            @Parameter(example = "2026-12-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reportes.resumen(desde, hasta);
    }
}
