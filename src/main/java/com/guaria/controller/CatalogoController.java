package com.guaria.controller;

import com.guaria.domain.Categoria;
import com.guaria.domain.Producto;
import com.guaria.dto.FiltroCatalogo;
import com.guaria.dto.Sugerencia;
import com.guaria.service.CategoriaService;
import com.guaria.service.ProductoService;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Catálogo con categorías (HU-01), búsqueda con sugerencias (HU-02) y
 * filtros y orden (HU-03). Todo se recibe por la dirección, así los filtros
 * se conservan al cambiar de página o de orden.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class CatalogoController {

    private final ProductoService productoService;
    private final CategoriaService categoriaService;

    public CatalogoController(ProductoService productoService, CategoriaService categoriaService) {
        this.productoService = productoService;
        this.categoriaService = categoriaService;
    }

    @GetMapping("/catalogo")
    public String listado(@ModelAttribute("filtro") FiltroCatalogo filtro, BindingResult binding, Model model) {
        Optional<Categoria> categoria = categoriaService.getPorSlug(filtro.getCategoria());
        if (categoria.isEmpty()) {
            filtro.setCategoria(null);
        }
        Page<Producto> pagina = productoService.buscarCatalogo(filtro, categoria.orElse(null));
        if (pagina.getContent().isEmpty() && filtro.getPagina() > 1 && pagina.getTotalPages() > 0) {
            return "redirect:" + filtro.url(pagina.getTotalPages());
        }
        model.addAttribute("pagina", pagina);
        model.addAttribute("busqueda", filtro.getQ());
        model.addAttribute("categoria", categoria.orElse(null));
        model.addAttribute("categoriaActiva", categoria.map(Categoria::getSlug).orElse(null));
        model.addAttribute("conteoProvincias", productoService.contarPorProvincia(filtro, categoria.orElse(null)));
        return "/catalogo/listado";
    }

    /* Hasta 5 sugerencias mientras se escribe en el buscador (HU-02) */
    @GetMapping("/catalogo/sugerencias")
    @ResponseBody
    public List<Sugerencia> sugerencias(@RequestParam(value = "q", required = false) String q) {
        return productoService.getSugerencias(q);
    }
}
