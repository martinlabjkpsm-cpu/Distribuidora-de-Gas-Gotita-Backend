package cl.duoc.backend.dto;

import cl.duoc.backend.modelo.Pago;
import cl.duoc.backend.modelo.Pedido;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** DTO de cobros y reportes (solo lectura). */
public final class ReporteDtos {

    private ReporteDtos() {
    }

    /** Un cobro registrado al confirmar la entrega. */
    public record PagoResponse(Integer id, String codigoPedido, String clienteNombre, String repartidorNombre,
                               String metodoPago, int monto, LocalDateTime fechaPago, String comprobante) {
        public static PagoResponse de(Pago pago) {
            Pedido p = pago.getPedido();
            return new PagoResponse(pago.getId(), p.getCodigo(), p.getCliente().getNombre(),
                    p.getRepartidor() == null ? null : p.getRepartidor().getNombre(),
                    p.getMetodoPago().name(), pago.getMonto(), pago.getFechaPago(), pago.getComprobante());
        }
    }

    /** Entregas y dinero recaudado por cada repartidor en el período. */
    public record EntregasRepartidor(String rut, String nombre, long entregas, long montoCobrado) {
    }

    /** Reporte de distribución de un período, calculado con los datos de la base. */
    public record ResumenResponse(LocalDate desde, LocalDate hasta, long totalPedidos,
                                  Map<String, Long> pedidosPorEstado, long totalCobrado,
                                  Map<String, Long> cobradoPorMetodo, List<EntregasRepartidor> entregasPorRepartidor,
                                  long productosCriticos) {
    }
}
