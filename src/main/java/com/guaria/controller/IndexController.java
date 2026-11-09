package com.guaria.controller;

import com.guaria.service.ArtesanoService;
import com.guaria.service.CategoriaService;
import com.guaria.service.ProductoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Página de inicio: categorías (HU-01), recién llegados y talleres.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class IndexController {

    private final CategoriaService categoriaService;
    private final ProductoService productoService;
    private final ArtesanoService artesanoService;

    public IndexController(CategoriaService categoriaService, ProductoService productoService,
            ArtesanoService artesanoService) {
        this.categoriaService = categoriaService;
        this.productoService = productoService;
        this.artesanoService = artesanoService;
    }

    @GetMapping({"/", "/index"})
    public String inicio(@RequestParam(value = "salida", required = false) String salida, Model model) {
        model.addAttribute("salida", salida != null);
        var conteo = categoriaService.getConteoProductos();
        model.addAttribute("categorias", categoriaService.getCategorias(true));
        model.addAttribute("conteoCategorias", conteo);
        model.addAttribute("totalProductos", conteo.values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("totalTalleres", artesanoService.contarActivos());
        model.addAttribute("totalProvincias", artesanoService.contarProvincias());
        model.addAttribute("recientes", productoService.getRecientes());
        model.addAttribute("talleres", artesanoService.getDestacados(3));
        return "/index";
    }
}
