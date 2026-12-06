package cl.duoc.backend.servicio;

import cl.duoc.backend.dto.CatalogoDtos.ProductoResponse;
import cl.duoc.backend.dto.ReporteDtos.EntregasRepartidor;
import cl.duoc.backend.dto.ReporteDtos.PagoResponse;
import cl.duoc.backend.dto.ReporteDtos.ResumenResponse;
import cl.duoc.backend.excepcion.SolicitudInvalidaException;
import cl.duoc.backend.modelo.EstadoPedido;
import cl.duoc.backend.modelo.Pago;
import cl.duoc.backend.modelo.Pedido;
import cl.duoc.backend.modelo.Usuario;
import cl.duoc.backend.repositorio.PagoRepository;
import cl.duoc.backend.repositorio.PedidoRepository;
import cl.duoc.backend.repositorio.ProductoRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cobros, ítems críticos y reportes. Todo se calcula con consultas a la base (nada en el frontend).
 * Si no llegan fechas, el período es el día de hoy.
 */
@Service
public class ReporteService {

    /** Stock igual o menor a este valor es crítico (regla del caso). */
    public static final int LIMITE_CRITICO = 20;

    private final PagoRepository pagos;
    private final PedidoRepository pedidos;
    private final ProductoRepository productos;

    public ReporteService(PagoRepository pagos, PedidoRepository pedidos, ProductoRepository productos) {
        this.pagos = pagos;
        this.pedidos = pedidos;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> listarPagos(LocalDate desde, LocalDate hasta) {
        LocalDate[] periodo = periodo(desde, hasta);
        return pagos.listarEntre(inicio(periodo[0]), fin(periodo[1])).stream().map(PagoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listarCriticos() {
        return productos.listarCriticos(LIMITE_CRITICO).stream().map(ProductoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ResumenResponse resumen(LocalDate desde, LocalDate hasta) {
        LocalDate[] periodo = periodo(desde, hasta);
        List<Pedido> lista = pedidos.findByFechaGreaterThanEqualAndFechaLessThanOrderByFechaDesc(
                inicio(periodo[0]), fin(periodo[1]));

        // Pedidos por estado (siempre aparecen los cuatro, aunque sea con 0)
        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoPedido e : EstadoPedido.values()) {
            porEstado.put(e.name(), lista.stream().filter(p -> p.getEstado() == e).count());
        }

        // Cobros del período: total y por método de pago
        List<Pago> cobros = pagos.listarEntre(inicio(periodo[0]), fin(periodo[1]));
        Map<String, Long> porMetodo = new LinkedHashMap<>();
        long totalCobrado = 0;
        for (Pago pg : cobros) {
            porMetodo.merge(pg.getPedido().getMetodoPago().name(), (long) pg.getMonto(), Long::sum);
            totalCobrado += pg.getMonto();
        }

        // Entregas por repartidor (pedidos ENTREGADO del período)
        Map<Integer, EntregasRepartidor> porRepartidor = new LinkedHashMap<>();
        for (Pedido p : lista) {
            Usuario r = p.getRepartidor();
            if (p.getEstado() != EstadoPedido.ENTREGADO || r == null) {
                continue;
            }
            EntregasRepartidor previo = porRepartidor.get(r.getId());
            long entregas = previo == null ? 1 : previo.entregas() + 1;
            long monto = (previo == null ? 0 : previo.montoCobrado()) + p.getTotal();
            porRepartidor.put(r.getId(), new EntregasRepartidor(r.getRut(), r.getNombre(), entregas, monto));
        }

        return new ResumenResponse(periodo[0], periodo[1], lista.size(), porEstado, totalCobrado, porMetodo,
                new ArrayList<>(porRepartidor.values()), productos.contarCriticos(LIMITE_CRITICO));
    }

    private LocalDate[] periodo(LocalDate desde, LocalDate hasta) {
        LocalDate d = desde == null ? LocalDate.now() : desde;
        LocalDate h = hasta == null ? d : hasta;
        if (h.isBefore(d)) {
            throw new SolicitudInvalidaException("La fecha 'hasta' no puede ser anterior a 'desde'");
        }
        return new LocalDate[] {d, h};
    }

    private LocalDateTime inicio(LocalDate dia) {
        return dia.atStartOfDay();
    }

    /** Fin exclusivo: el día siguiente a las 00:00, para incluir todo el día 'hasta'. */
    private LocalDateTime fin(LocalDate dia) {
        return dia.plusDays(1).atStartOfDay();
    }
}
