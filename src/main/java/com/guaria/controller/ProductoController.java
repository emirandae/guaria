package com.guaria.controller;

import com.guaria.domain.Producto;
import com.guaria.service.ProductoService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/**
 * Detalle público de un producto (HU-04): fotos, precio con IVA, descripción,
 * materiales, medidas, artesano y comunidad de origen.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class ProductoController {

    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping("/producto/{idProducto}")
    public String detalle(@PathVariable("idProducto") Integer idProducto, Model model) {
        // Un producto desactivado ya no se muestra en la tienda (HU-16)
        Producto producto = productoService.getDetalle(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("producto", producto);
        model.addAttribute("masDelArtesano", productoService.getMasDelArtesano(producto, 4));
        model.addAttribute("totalDelArtesano", productoService.getDelArtesano(producto.getArtesano().getIdArtesano()).size());
        model.addAttribute("categoriaActiva", producto.getCategoria().getSlug());
        return "/producto/detalle";
    }
}
