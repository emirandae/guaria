package com.guaria.repository;

import com.guaria.domain.Producto;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    /*
     * Catálogo público (HU-01, HU-02, HU-03). Cada filtro es opcional: si el
     * parámetro viene nulo no se aplica. La comparación con LIKE no distingue
     * mayúsculas ni tildes porque la base usa utf8mb4_unicode_ci.
     */
    @Query(value = """
            SELECT p FROM Producto p JOIN p.artesano a JOIN p.categoria c
            WHERE p.activo = true AND a.activo = true
              AND (:idCategoria IS NULL OR c.idCategoria = :idCategoria)
              AND (:texto IS NULL OR p.nombre LIKE :texto OR p.descripcion LIKE :texto
                   OR a.nombreTaller LIKE :texto OR a.provincia LIKE :texto
                   OR a.canton LIKE :texto OR a.comunidad LIKE :texto)
              AND (:todasProvincias = true OR a.provincia IN (:provincias))
              AND (:minimo IS NULL OR p.precio >= :minimo)
              AND (:maximo IS NULL OR p.precio <= :maximo)
              AND (:soloDisponibles = false OR p.existencias > 0)
            """,
            countQuery = """
            SELECT COUNT(p) FROM Producto p JOIN p.artesano a JOIN p.categoria c
            WHERE p.activo = true AND a.activo = true
              AND (:idCategoria IS NULL OR c.idCategoria = :idCategoria)
              AND (:texto IS NULL OR p.nombre LIKE :texto OR p.descripcion LIKE :texto
                   OR a.nombreTaller LIKE :texto OR a.provincia LIKE :texto
                   OR a.canton LIKE :texto OR a.comunidad LIKE :texto)
              AND (:todasProvincias = true OR a.provincia IN (:provincias))
              AND (:minimo IS NULL OR p.precio >= :minimo)
              AND (:maximo IS NULL OR p.precio <= :maximo)
              AND (:soloDisponibles = false OR p.existencias > 0)
            """)
    Page<Producto> buscarCatalogo(@Param("idCategoria") Integer idCategoria,
            @Param("texto") String texto,
            @Param("todasProvincias") boolean todasProvincias,
            @Param("provincias") Collection<String> provincias,
            @Param("minimo") BigDecimal minimo,
            @Param("maximo") BigDecimal maximo,
            @Param("soloDisponibles") boolean soloDisponibles,
            Pageable pageable);

    /* Cuántos productos hay por provincia, para los filtros del catálogo (HU-03) */
    @Query("""
            SELECT a.provincia, COUNT(p) FROM Producto p JOIN p.artesano a JOIN p.categoria c
            WHERE p.activo = true AND a.activo = true
              AND (:idCategoria IS NULL OR c.idCategoria = :idCategoria)
              AND (:texto IS NULL OR p.nombre LIKE :texto OR p.descripcion LIKE :texto
                   OR a.nombreTaller LIKE :texto OR a.provincia LIKE :texto
                   OR a.canton LIKE :texto OR a.comunidad LIKE :texto)
            GROUP BY a.provincia
            ORDER BY COUNT(p) DESC
            """)
    List<Object[]> contarPorProvincia(@Param("idCategoria") Integer idCategoria, @Param("texto") String texto);

    /* Cuántos productos activos tiene cada categoría (página de inicio) */
    @Query("SELECT p.categoria.idCategoria, COUNT(p) FROM Producto p WHERE p.activo = true GROUP BY p.categoria.idCategoria")
    List<Object[]> contarPorCategoria();

    /* Cuántos productos activos tiene cada artesano (listado del panel, HU-18) */
    @Query("SELECT p.artesano.idArtesano, COUNT(p) FROM Producto p WHERE p.activo = true GROUP BY p.artesano.idArtesano")
    List<Object[]> contarActivosPorArtesano();

    /* Sugerencias del buscador (HU-02) */
    List<Producto> findTop5ByActivoTrueAndNombreContainingOrderByNombreAsc(String texto);

    /* Recién llegados de la página de inicio */
    List<Producto> findTop4ByActivoTrueOrderByFechaCreacionDescIdProductoDesc();

    /* Productos activos de un artesano: perfil (HU-05) y "Más de este taller" */
    List<Producto> findByArtesano_IdArtesanoAndActivoTrueOrderByFechaCreacionDesc(Integer idArtesano);

    /* Todos los productos de un artesano, para el panel (HU-18) */
    List<Producto> findByArtesano_IdArtesanoOrderByNombreAsc(Integer idArtesano);

    long countByArtesano_IdArtesanoAndActivoTrue(Integer idArtesano);

    long countByArtesano_IdArtesano(Integer idArtesano);

    long countByActivoTrue();

    long countByActivoFalse();

    long countByActivoTrueAndExistencias(Integer existencias);

    long countByActivoTrueAndExistenciasBetween(Integer desde, Integer hasta);

    /* Listado del panel de productos con sus filtros (HU-16) */
    @Query(value = """
            SELECT p FROM Producto p JOIN p.artesano a JOIN p.categoria c
            WHERE (:texto IS NULL OR p.nombre LIKE :texto OR a.nombreTaller LIKE :texto)
              AND (:idCategoria IS NULL OR c.idCategoria = :idCategoria)
              AND (:activo IS NULL OR p.activo = :activo)
              AND (:soloStockBajo = false OR p.existencias <= :stockBajo)
            """,
            countQuery = """
            SELECT COUNT(p) FROM Producto p JOIN p.artesano a JOIN p.categoria c
            WHERE (:texto IS NULL OR p.nombre LIKE :texto OR a.nombreTaller LIKE :texto)
              AND (:idCategoria IS NULL OR c.idCategoria = :idCategoria)
              AND (:activo IS NULL OR p.activo = :activo)
              AND (:soloStockBajo = false OR p.existencias <= :stockBajo)
            """)
    Page<Producto> buscarPanel(@Param("texto") String texto,
            @Param("idCategoria") Integer idCategoria,
            @Param("activo") Boolean activo,
            @Param("soloStockBajo") boolean soloStockBajo,
            @Param("stockBajo") int stockBajo,
            Pageable pageable);
}
