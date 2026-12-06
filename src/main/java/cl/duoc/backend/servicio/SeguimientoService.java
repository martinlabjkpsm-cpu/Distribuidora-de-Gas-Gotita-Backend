package cl.duoc.backend.servicio;

import cl.duoc.backend.dto.SeguimientoDtos.SeguimientoResponse;
import cl.duoc.backend.dto.SeguimientoDtos.UbicacionRequest;
import cl.duoc.backend.dto.SeguimientoDtos.UbicacionResponse;
import cl.duoc.backend.excepcion.NoEncontradoException;
import cl.duoc.backend.modelo.EstadoPedido;
import cl.duoc.backend.modelo.Pedido;
import cl.duoc.backend.modelo.UbicacionRepartidor;
import cl.duoc.backend.modelo.Usuario;
import cl.duoc.backend.repositorio.PedidoRepository;
import cl.duoc.backend.repositorio.UbicacionRepartidorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class SeguimientoService {

    private final PedidoRepository pedidos;
    private final UbicacionRepartidorRepository ubicaciones;
    private final PedidoService pedidoService;

    public SeguimientoService(PedidoRepository pedidos, UbicacionRepartidorRepository ubicaciones,
                              PedidoService pedidoService) {
        this.pedidos = pedidos;
        this.ubicaciones = ubicaciones;
        this.pedidoService = pedidoService;
    }

    @Transactional
    public UbicacionResponse registrarUbicacion(Usuario repartidor, UbicacionRequest req) {
        UbicacionRepartidor nueva = ubicaciones.save(new UbicacionRepartidor(repartidor, req.latitud(), req.longitud()));
        return UbicacionResponse.de(nueva);
    }

    @Transactional(readOnly = true)
    public SeguimientoResponse seguimiento(Integer idPedido, Usuario actual) {
        
        pedidoService.obtener(idPedido, actual);
        Pedido p = pedidos.findById(idPedido)
                .orElseThrow(() -> new NoEncontradoException("No existe el pedido " + idPedido));

        Usuario rep = p.getRepartidor();
        UbicacionResponse ubicacion = null;
        if (p.getEstado() == EstadoPedido.EN_CAMINO && rep != null) {
            ubicacion = ubicaciones.findFirstByRepartidorIdOrderByFechaHoraDesc(rep.getId())
                    .map(UbicacionResponse::de)
                    .orElse(null);
        }
        return new SeguimientoResponse(p.getId(), p.getCodigo(), p.getEstado(), p.getDireccion(),
                p.getLatitudEntrega(), p.getLongitudEntrega(),
                rep == null ? null : rep.getNombre(), ubicacion);
    }
}