package cl.duoc.backend.controlador;

import cl.duoc.backend.dto.SeguimientoDtos.SeguimientoResponse;
import cl.duoc.backend.dto.SeguimientoDtos.UbicacionRequest;
import cl.duoc.backend.dto.SeguimientoDtos.UbicacionResponse;
import cl.duoc.backend.servicio.SeguimientoService;
import cl.duoc.backend.servicio.UsuarioActualService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Seguimiento", description = "Mapa: ubicación del repartidor y punto de entrega del pedido")
public class SeguimientoController {

    private final SeguimientoService seguimiento;
    private final UsuarioActualService usuarioActual;

    public SeguimientoController(SeguimientoService seguimiento, UsuarioActualService usuarioActual) {
        this.seguimiento = seguimiento;
        this.usuarioActual = usuarioActual;
    }

    @PostMapping("/ubicaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('REPARTIDOR')")
    @Operation(summary = "Registrar mi ubicación", description = "REPARTIDOR. Guarda su posición actual (GPS o punto marcado en el mapa).")
    @ApiResponse(responseCode = "201", description = "Ubicación guardada")
    @ApiResponse(responseCode = "400", description = "Latitud o longitud fuera de rango")
    @ApiResponse(responseCode = "403", description = "El rol no es REPARTIDOR")
    public UbicacionResponse registrar(@Valid @RequestBody UbicacionRequest req, Authentication auth) {
        return seguimiento.registrarUbicacion(usuarioActual.obtener(auth), req);
    }

    @GetMapping("/pedidos/{id}/seguimiento")
    @Operation(summary = "Seguimiento en el mapa", description = "Mismo permiso que el detalle del pedido. Devuelve el punto de entrega "
            + "y, solo si el pedido está EN CAMINO, la última ubicación del repartidor asignado.")
    @ApiResponse(responseCode = "200", description = "Datos para el mapa")
    @ApiResponse(responseCode = "403", description = "El pedido es de otra persona o de otro repartidor")
    @ApiResponse(responseCode = "404", description = "No existe el pedido")
    public SeguimientoResponse seguimiento(@PathVariable Integer id, Authentication auth) {
        return seguimiento.seguimiento(id, usuarioActual.obtener(auth));
    }
}