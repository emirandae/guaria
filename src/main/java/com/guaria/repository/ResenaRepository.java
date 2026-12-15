package com.guaria.repository;

import com.guaria.domain.Resena;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResenaRepository extends JpaRepository<Resena, Integer> {

    /* Las más recientes primero (HU-14) */
    List<Resena> findByProducto_IdProductoOrderByFechaCreacionDescIdResenaDesc(Integer idProducto, Pageable pagina);

    boolean existsByUsuario_IdUsuarioAndProducto_IdProducto(Integer idUsuario, Integer idProducto);

    /* Cuántas reseñas tiene cada cantidad de estrellas: [estrellas, cantidad] */
    @Query("SELECT r.estrellas, COUNT(r) FROM Resena r WHERE r.producto.idProducto = :idProducto GROUP BY r.estrellas")
    List<Object[]> contarPorEstrellas(@Param("idProducto") Integer idProducto);

    @Query("SELECT AVG(r.estrellas) FROM Resena r WHERE r.producto.idProducto = :idProducto")
    Double promedio(@Param("idProducto") Integer idProducto);

    long countByProducto_IdProducto(Integer idProducto);
}
