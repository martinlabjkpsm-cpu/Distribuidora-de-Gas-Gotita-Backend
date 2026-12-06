package cl.duoc.backend.repositorio;

import cl.duoc.backend.modelo.Pago;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PagoRepository extends JpaRepository<Pago, Integer> {
    Optional<Pago> findByPedidoId(Integer idPedido);
    boolean existsByPedidoId(Integer idPedido);

    /** Cobros de un período con su pedido, cliente y repartidor (una sola consulta). */
    @Query("select pg from Pago pg join fetch pg.pedido p join fetch p.cliente left join fetch p.repartidor "
            + "where pg.fechaPago >= :desde and pg.fechaPago < :hasta order by pg.fechaPago desc")
    List<Pago> listarEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
