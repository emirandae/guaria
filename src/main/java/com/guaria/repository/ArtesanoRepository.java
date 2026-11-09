package com.guaria.repository;

import com.guaria.domain.Artesano;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArtesanoRepository extends JpaRepository<Artesano, Integer> {

    List<Artesano> findByActivoTrueOrderByNombreTallerAsc();

    List<Artesano> findByActivoTrueOrderByIdArtesanoAsc();

    Optional<Artesano> findByNombreTaller(String nombreTaller);

    /* Sugerencias del buscador: talleres (HU-02) */
    List<Artesano> findTop3ByActivoTrueAndNombreTallerContainingOrderByNombreTallerAsc(String texto);

    /* Sugerencias del buscador: cantones y comunidades donde hay talleres (HU-02) */
    @Query("""
            SELECT DISTINCT a.canton, a.provincia FROM Artesano a
            WHERE a.activo = true AND (a.canton LIKE :texto OR a.comunidad LIKE :texto)
            """)
    List<Object[]> buscarLugares(@Param("texto") String texto);

    @Query("SELECT COUNT(DISTINCT a.provincia) FROM Artesano a WHERE a.activo = true")
    long contarProvincias();

    long countByActivoTrue();
}
