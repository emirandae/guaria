package com.guaria.repository;

import com.guaria.domain.EstadoPedido;
import com.guaria.domain.Pedido;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    /* "Mis pedidos" (HU-12): del más reciente al más antiguo */
    List<Pedido> findByUsuario_IdUsuarioOrderByFechaCreacionDescIdPedidoDesc(Integer idUsuario);

    /* Un pedido solo lo puede ver su dueño */
    Optional<Pedido> findByIdPedidoAndUsuario_IdUsuario(Integer idPedido, Integer idUsuario);

    /*
     * Panel de pedidos (HU-17): con filtro de estado opcional y los pagos en
     * revisión primero; dentro de cada grupo, los más recientes arriba.
     */
    @Query("""
            SELECT p FROM Pedido p
            WHERE (:estado IS NULL OR p.estado = :estado)
            ORDER BY CASE WHEN p.estado = com.guaria.domain.EstadoPedido.PAGO_EN_REVISION THEN 0 ELSE 1 END,
                     p.fechaCreacion DESC, p.idPedido DESC
            """)
    List<Pedido> buscarPanel(@Param("estado") EstadoPedido estado);

    /* Cantidad de pedidos por estado, para los filtros del panel */
    @Query("SELECT p.estado, COUNT(p) FROM Pedido p GROUP BY p.estado")
    List<Object[]> contarPorEstado();

    long countByEstado(EstadoPedido estado);

    /* Pedidos SINPE cuyo plazo de 24 horas ya venció (HU-17) */
    List<Pedido> findByEstadoAndApartadoHastaBefore(EstadoPedido estado, LocalDateTime limite);

    /*
     * Pedido entregado del cliente que incluye el producto: es la condición
     * para poder calificarlo (HU-14).
     */
    @Query("""
            SELECT p FROM Pedido p JOIN p.lineas l
            WHERE p.usuario.idUsuario = :idUsuario AND l.producto.idProducto = :idProducto
              AND p.estado = com.guaria.domain.EstadoPedido.ENTREGADO
            ORDER BY p.fechaCreacion DESC
            """)
    List<Pedido> entregadosConProducto(@Param("idUsuario") Integer idUsuario, @Param("idProducto") Integer idProducto);
}
