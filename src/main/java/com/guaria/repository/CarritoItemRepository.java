package com.guaria.repository;

import com.guaria.domain.CarritoItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CarritoItemRepository extends JpaRepository<CarritoItem, Integer> {

    List<CarritoItem> findByUsuario_IdUsuarioOrderByIdItemAsc(Integer idUsuario);

    Optional<CarritoItem> findByUsuario_IdUsuarioAndProducto_IdProducto(Integer idUsuario, Integer idProducto);

    Optional<CarritoItem> findByIdItemAndUsuario_IdUsuario(Integer idItem, Integer idUsuario);

    /* Unidades en el carrito, para el contador del encabezado */
    @Query("SELECT COALESCE(SUM(c.cantidad), 0) FROM CarritoItem c WHERE c.usuario.idUsuario = :idUsuario")
    Long contarUnidades(@Param("idUsuario") Integer idUsuario);
}
