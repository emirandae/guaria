package com.guaria.repository;

import com.guaria.domain.Favorito;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FavoritoRepository extends JpaRepository<Favorito, Integer> {

    List<Favorito> findByUsuario_IdUsuarioOrderByFechaCreacionDesc(Integer idUsuario);

    Optional<Favorito> findByUsuario_IdUsuarioAndProducto_IdProducto(Integer idUsuario, Integer idProducto);

    /* Clientes que tienen el producto en favoritos, para avisarles (HU-13) */
    List<Favorito> findByProducto_IdProducto(Integer idProducto);

    /* Productos marcados con el corazón, para pintar el ícono en las tarjetas */
    @Query("SELECT f.producto.idProducto FROM Favorito f WHERE f.usuario.idUsuario = :idUsuario")
    List<Integer> idsDeProductos(@Param("idUsuario") Integer idUsuario);
}
