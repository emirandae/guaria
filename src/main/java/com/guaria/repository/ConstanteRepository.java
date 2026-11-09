package com.guaria.repository;

import com.guaria.domain.Constante;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConstanteRepository extends JpaRepository<Constante, Integer> {

    Optional<Constante> findByAtributo(String atributo);
}
