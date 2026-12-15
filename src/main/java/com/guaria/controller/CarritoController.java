package com.guaria.controller;

import com.guaria.domain.Usuario;
import com.guaria.dto.Regalo;
import com.guaria.dto.ResultadoCarrito;
import com.guaria.dto.ResumenCarrito;
import com.guaria.seguridad.Destino;
import com.guaria.service.CarritoService;
import com.guaria.service.ConstanteService;
import com.guaria.service.UsuarioService;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Carrito de compras (HU-08) con la opción de empacar para regalo (HU-15).
 * Requiere el rol USER (ver tabla ruta).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/carrito")
public class CarritoController {

    private final CarritoService carritoService;
    private final UsuarioService usuarioService;
    private final ConstanteService constanteService;
    private final Mensajes mensajes;

    public CarritoController(CarritoService carritoService, UsuarioService usuarioService,
            ConstanteService constanteService, Mensajes mensajes) {
        this.carritoService = carritoService;
        this.usuarioService = usuarioService;
        this.constanteService = constanteService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(Model model, HttpSession session) {
        ResumenCarrito resumen = carritoService.getResumen(idUsuario());
        Regalo regalo = (Regalo) session.getAttribute(Regalo.SESION);
        if (regalo == null) {
            regalo = new Regalo();
        }
        model.addAttribute("resumen", resumen);
        model.addAttribute("regalo", regalo);
        model.addAttribute("costoRegalo", costoRegalo());
        model.addAttribute("maximoMensaje", maximoMensaje());

        // Con "Empacar para regalo" se suman ₡1 500 al total (HU-15); el IVA se recalcula sobre el total
        BigDecimal total = regalo.isActivo() ? resumen.getTotal().add(costoRegalo()) : resumen.getTotal();
        BigDecimal divisor = BigDecimal.ONE.add(BigDecimal.valueOf(resumen.getPorcentajeIva()).movePointLeft(2));
        BigDecimal subtotal = total.divide(divisor, 2, java.math.RoundingMode.HALF_UP);
        model.addAttribute("totalCarrito", total);
        model.addAttribute("subtotalCarrito", subtotal);
        model.addAttribute("ivaCarrito", total.subtract(subtotal));
        return "/carrito/listado";
    }

    /*
     * "Continuar al pago": guarda en la sesión si el pedido va empacado para
     * regalo y su mensaje (hasta 200 caracteres) y pasa a "Entrega y pago".
     */
    @PostMapping("/continuar")
    public String continuar(@RequestParam(value = "regalo", defaultValue = "false") boolean conRegalo,
            @RequestParam(value = "mensaje", required = false) String mensaje,
            HttpSession session, RedirectAttributes redirectAttributes) {
        String texto = mensaje == null ? "" : mensaje.trim();
        Regalo regalo = new Regalo();
        regalo.setActivo(conRegalo);
        regalo.setMensaje(conRegalo ? texto : "");
        session.setAttribute(Regalo.SESION, regalo);
        if (conRegalo && texto.length() > maximoMensaje()) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("regalo.error.largo", maximoMensaje()));
            return "redirect:/carrito/listado";
        }
        ResumenCarrito resumen = carritoService.getResumen(idUsuario());
        if (resumen.isVacio() || resumen.getUnidades() == 0) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("pago.error.carritoVacio"));
            return "redirect:/carrito/listado";
        }
        if (resumen.isConAvisos()) {
            redirectAttributes.addFlashAttribute("aviso", mensajes.get("pago.error.carritoAvisos"));
            return "redirect:/carrito/listado";
        }
        return "redirect:/pedido/pago";
    }

    private BigDecimal costoRegalo() {
        return constanteService.getDecimal(ConstanteService.REGALO_COSTO, new BigDecimal("1500"));
    }

    private int maximoMensaje() {
        return constanteService.getEntero(ConstanteService.REGALO_MAXIMO, 200);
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
