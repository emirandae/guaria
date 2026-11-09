package com.guaria.service;

import com.guaria.domain.Categoria;
import com.guaria.repository.CategoriaRepository;
import com.guaria.repository.ProductoRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<Categoria> getCategorias(boolean activas) {
        if (activas) {
            return categoriaRepository.findByActivoTrueOrderByIdCategoriaAsc();
        }
        return categoriaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Categoria> getCategoria(Integer idCategoria) {
        return idCategoria == null ? Optional.empty() : categoriaRepository.findById(idCategoria);
    }

    @Transactional(readOnly = true)
    public Optional<Categoria> getPorSlug(String slug) {
        if (slug == null || slug.isBlank()) {
            return Optional.empty();
        }
        return categoriaRepository.findBySlug(slug.trim()).filter(Categoria::isActivo);
    }

    /* idCategoria -> cantidad de productos activos */
    @Transactional(readOnly = true)
    public Map<Integer, Long> getConteoProductos() {
        Map<Integer, Long> conteo = new HashMap<>();
        for (Object[] fila : productoRepository.contarPorCategoria()) {
            conteo.put((Integer) fila[0], ((Number) fila[1]).longValue());
        }
        return conteo;
    }
}
