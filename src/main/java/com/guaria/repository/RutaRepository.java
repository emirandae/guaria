package com.guaria.repository;

import com.guaria.domain.Ruta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RutaRepository extends JpaRepository<Ruta, Integer> {

    /* En el orden en que se registraron: la primera regla que coincide se aplica */
    List<Ruta> findAllByOrderByIdRutaAsc();
}
