package com.guaria.controller;

import com.guaria.domain.Usuario;
import com.guaria.dto.ResultadoCarrito;
import com.guaria.seguridad.Destino;
import com.guaria.service.CarritoService;
import com.guaria.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Carrito de compras (HU-08). Requiere el rol USER (ver tabla ruta).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/carrito")
public class CarritoController {

    private final CarritoService carritoService;
    private final UsuarioService usuarioService;
    private final Mensajes mensajes;

    public CarritoController(CarritoService carritoService, UsuarioService usuarioService, Mensajes mensajes) {
        this.carritoService = carritoService;
        this.usuarioService = usuarioService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        model.addAttribute("resumen", carritoService.getResumen(idUsuario()));
        return "/carrito/listado";
    }

    /* "Agregar al carrito" desde el detalle o una tarjeta */
    @PostMapping("/agregar")
    public String agregar(@RequestParam("idProducto") Integer idProducto,
            @RequestParam(value = "cantidad", defaultValue = "1") int cantidad,
            @RequestParam(value = "destino", required = false) String destino,
            RedirectAttributes redirectAttributes) {
        try {
            ResultadoCarrito r = carritoService.agregar(idUsuario(), idProducto, cantidad);
            avisar(r, redirectAttributes);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:" + Destino.o(destino, "/carrito/listado");
    }

    @PostMapping("/actualizar")
    public String actualizar(@RequestParam("idItem") Integer idItem,
            @RequestParam("cantidad") int cantidad,
            RedirectAttributes redirectAttributes) {
        try {
            ResultadoCarrito r = carritoService.actualizar(idUsuario(), idItem, cantidad);
            if (r.getEstado() != ResultadoCarrito.Estado.AGREGADO) {
                avisar(r, redirectAttributes);
            }
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:/carrito/listado";
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam("idItem") Integer idItem, RedirectAttributes redirectAttributes) {
        try {
            String nombre = carritoService.eliminar(idUsuario(), idItem);
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get("carrito.eliminado", nombre));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:/carrito/listado";
    }

    private void avisar(ResultadoCarrito r, RedirectAttributes redirectAttributes) {
        switch (r.getEstado()) {
            case AGREGADO ->
                redirectAttributes.addFlashAttribute("todoOk", mensajes.get("carrito.agregado", r.getProducto()));
            case LIMITADO ->
                redirectAttributes.addFlashAttribute("aviso", mensajes.get("carrito.limitado", r.getDisponibles(), r.getProducto()));
            case AGOTADO ->
                redirectAttributes.addFlashAttribute("error", mensajes.get("carrito.agotado", r.getProducto()));
            case NO_DISPONIBLE ->
                redirectAttributes.addFlashAttribute("error", mensajes.get("carrito.noDisponible", r.getProducto()));
            case ELIMINADO ->
                redirectAttributes.addFlashAttribute("todoOk", mensajes.get("carrito.eliminado", r.getProducto()));
            default -> {
            }
        }
    }

    private Integer idUsuario() {
        return usuarioService.getUsuarioActual()
                .map(Usuario::getIdUsuario)
                .orElseThrow(() -> new IllegalStateException("Se requiere iniciar sesión"));
    }
}
