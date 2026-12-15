package com.guaria.controller;

import com.guaria.domain.Producto;
import com.guaria.domain.Usuario;
import com.guaria.dto.ResenaForm;
import com.guaria.service.ConstanteService;
import com.guaria.service.ProductoService;
import com.guaria.service.ResenaService;
import com.guaria.service.UsuarioService;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * Detalle público de un producto (HU-04): fotos, precio con IVA, descripción,
 * materiales, medidas, artesano y comunidad de origen. Muestra también las
 * reseñas y, a quien recibió el producto, el formulario para calificarlo
 * (HU-14).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class ProductoController {

    /* Reseñas que se muestran al abrir la página; "Ver todas" muestra hasta 50 */
    private static final int RESENAS_INICIALES = 3;
    private static final int RESENAS_TODAS = 50;

    private final ProductoService productoService;
    private final ResenaService resenaService;
    private final UsuarioService usuarioService;
    private final ConstanteService constanteService;

    public ProductoController(ProductoService productoService, ResenaService resenaService,
            UsuarioService usuarioService, ConstanteService constanteService) {
        this.productoService = productoService;
        this.resenaService = resenaService;
        this.usuarioService = usuarioService;
        this.constanteService = constanteService;
    }

    @GetMapping("/producto/{idProducto}")
    public String detalle(@PathVariable("idProducto") Integer idProducto,
            @RequestParam(value = "resenas", required = false) String resenas, Model model) {
        // Un producto desactivado ya no se muestra en la tienda (HU-16)
        Producto producto = productoService.getDetalle(idProducto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("producto", producto);
        model.addAttribute("masDelArtesano", productoService.getMasDelArtesano(producto, 4));
        model.addAttribute("totalDelArtesano", productoService.getDelArtesano(producto.getArtesano().getIdArtesano()).size());
        model.addAttribute("categoriaActiva", producto.getCategoria().getSlug());

        // Reseñas (HU-14): promedio, cantidad y las más recientes primero
        boolean todas = "todas".equals(resenas);
        model.addAttribute("resumenResenas", resenaService.resumen(idProducto));
        model.addAttribute("resenas", resenaService.recientes(idProducto, todas ? RESENAS_TODAS : RESENAS_INICIALES));
        model.addAttribute("todasLasResenas", todas);
        model.addAttribute("maximoComentario", constanteService.getEntero(ConstanteService.RESENA_MAXIMO, 500));

        // Solo quien recibió el producto en un pedido entregado puede calificarlo
        Optional<Usuario> usuario = usuarioService.getUsuarioActual();
        model.addAttribute("pedidoParaCalificar", usuario
                .flatMap(u -> resenaService.pedidoParaCalificar(u.getIdUsuario(), idProducto))
                .orElse(null));
        model.addAttribute("yaCalifico", usuario
                .map(u -> resenaService.yaCalifico(u.getIdUsuario(), idProducto))
                .orElse(false));
        if (!model.containsAttribute("resenaForm")) {
            model.addAttribute("resenaForm", new ResenaForm());
        }
        return "/producto/detalle";
    }
}
