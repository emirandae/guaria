package com.guaria.controller;

import com.guaria.domain.Artesano;
import com.guaria.domain.Producto;
import com.guaria.service.ArtesanoService;
import com.guaria.service.ProductoService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/**
 * Perfiles públicos de los artesanos (HU-05).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class ArtesanoController {

    private final ArtesanoService artesanoService;
    private final ProductoService productoService;

    public ArtesanoController(ArtesanoService artesanoService, ProductoService productoService) {
        this.artesanoService = artesanoService;
        this.productoService = productoService;
    }

    @GetMapping("/artesano/listado")
    public String listado(Model model) {
        model.addAttribute("artesanos", artesanoService.getArtesanos());
        model.addAttribute("conteo", artesanoService.getProductosActivosPorArtesano());
        model.addAttribute("categoriaActiva", "artesanos");
        return "/artesano/listado";
    }

    @GetMapping("/artesano/{idArtesano}")
    public String perfil(@PathVariable("idArtesano") Integer idArtesano, Model model) {
        Artesano artesano = artesanoService.getPerfil(idArtesano)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<Producto> productos = productoService.getDelArtesano(idArtesano);
        model.addAttribute("artesano", artesano);
        model.addAttribute("productos", productos);
        model.addAttribute("agotados", productos.stream().filter(Producto::isAgotado).count());
        model.addAttribute("categoriaActiva", "artesanos");
        return "/artesano/perfil";
    }
}
