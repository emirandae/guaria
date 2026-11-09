package com.guaria.repository;

import com.guaria.domain.Categoria;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    List<Categoria> findByActivoTrueOrderByIdCategoriaAsc();

    Optional<Categoria> findBySlug(String slug);
}
