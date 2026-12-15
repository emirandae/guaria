package com.guaria.controller;

import com.guaria.domain.Cantones;
import com.guaria.domain.EstadoPedido;
import com.guaria.domain.Pedido;
import com.guaria.domain.Provincias;
import com.guaria.domain.Usuario;
import com.guaria.dto.ComprobanteForm;
import com.guaria.dto.PagoForm;
import com.guaria.dto.Regalo;
import com.guaria.dto.ResumenCarrito;
import com.guaria.service.CarritoService;
import com.guaria.service.ComprobanteService;
import com.guaria.service.ConstanteService;
import com.guaria.service.NegocioException;
import com.guaria.service.PedidoService;
import com.guaria.service.UsuarioService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Compra y seguimiento de pedidos del cliente: entrega y pago (HU-09, HU-10,
 * HU-15), confirmación y comprobante electrónico (HU-11) y "Mis pedidos"
 * (HU-12). Requiere el rol USER (ver tabla ruta).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/pedido")
public class PedidoController {

    private final PedidoService pedidoService;
    private final CarritoService carritoService;
    private final UsuarioService usuarioService;
    private final ComprobanteService comprobanteService;
    private final ConstanteService constanteService;
    private final Mensajes mensajes;

    public PedidoController(PedidoService pedidoService, CarritoService carritoService, UsuarioService usuarioService,
            ComprobanteService comprobanteService, ConstanteService constanteService, Mensajes mensajes) {
        this.pedidoService = pedidoService;
        this.carritoService = carritoService;
        this.usuarioService = usuarioService;
        this.comprobanteService = comprobanteService;
        this.constanteService = constanteService;
        this.mensajes = mensajes;
    }

    // ------------------------------------------------------------ entrega y pago (P7)
    @GetMapping("/pago")
    public String pago(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        Usuario usuario = usuario();
        String aviso = revisarCarrito(usuario.getIdUsuario());
        if (aviso != null) {
            redirectAttributes.addFlashAttribute("aviso", mensajes.get(aviso));
            return "redirect:/carrito/listado";
        }
        model.addAttribute("pagoForm", formularioInicial(usuario));
        return mostrarPago((PagoForm) model.getAttribute("pagoForm"), model, session);
    }

    @PostMapping("/pago")
    public String pagar(@Valid @ModelAttribute("pagoForm") PagoForm form, BindingResult resultado,
            Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        Usuario usuario = usuario();
        String aviso = revisarCarrito(usuario.getIdUsuario());
        if (aviso != null) {
            redirectAttributes.addFlashAttribute("aviso", mensajes.get(aviso));
            return "redirect:/carrito/listado";
        }
        pedidoService.validar(form, resultado);
        if (resultado.hasErrors()) {
            form.olvidarTarjeta();
            return mostrarPago(form, model, session);
        }
        try {
            Pedido pedido = pedidoService.crear(usuario.getIdUsuario(), form, regalo(session), urlBase());
            session.removeAttribute(Regalo.SESION);
            if (pedido.isEsperaComprobante()) {
                return "redirect:/pedido/" + pedido.getIdPedido() + "/sinpe";
            }
            return "redirect:/pedido/" + pedido.getIdPedido() + "/confirmacion";
        } catch (NegocioException e) {
            // Tarjeta rechazada o sin unidades: el carrito queda intacto y se explica el motivo (HU-10)
            model.addAttribute("errorPago", mensajes.get(e.getClave(), e.getArgumentos()));
            form.olvidarTarjeta();
            return mostrarPago(form, model, session);
        }
    }

    private String mostrarPago(PagoForm form, Model model, HttpSession session) {
        Usuario usuario = usuario();
        Regalo regalo = regalo(session);
        model.addAttribute("resumen", pedidoService.resumir(usuario.getIdUsuario(), regalo, form.getMetodoEntrega(),
                form.getProvincia(), form.getCanton()));
        model.addAttribute("regalo", regalo);
        model.addAttribute("provincias", Provincias.TODAS);
        model.addAttribute("cantones", form.getProvincia() != null
                ? Cantones.POR_PROVINCIA.getOrDefault(form.getProvincia(), List.of()) : List.of());
        model.addAttribute("cantonesJson", Cantones.json());
        model.addAttribute("costoGam", constanteService.getDecimal(ConstanteService.ENVIO_GAM, new BigDecimal("2500")));
        model.addAttribute("costoFuera", constanteService.getDecimal(ConstanteService.ENVIO_FUERA, new BigDecimal("3500")));
        model.addAttribute("minimoEnvioGratis", constanteService.getDecimal(ConstanteService.ENVIO_GRATIS, new BigDecimal("40000")));
        model.addAttribute("numeroSinpe", pedidoService.getNumeroSinpe());
        return "/pedido/pago";
    }

    /* Clave del aviso si el carrito está vacío o tiene productos que cambiaron; null si se puede pagar */
    private String revisarCarrito(Integer idUsuario) {
        ResumenCarrito carrito = carritoService.getResumen(idUsuario);
        if (carrito.isVacio() || carrito.getUnidades() == 0) {
            return "pago.error.carritoVacio";
        }
        return carrito.isConAvisos() ? "pago.error.carritoAvisos" : null;
    }

    /* Se llenan los datos de la cuenta y la última dirección usada */
    private PagoForm formularioInicial(Usuario usuario) {
        PagoForm form = new PagoForm();
        form.setDestinatario(usuario.getNombre());
        form.setTelefono(usuario.getTelefono());
        List<Pedido> anteriores = pedidoService.getMisPedidos(usuario.getIdUsuario());
        anteriores.stream().filter(Pedido::isEnvio).findFirst().ifPresent(p -> {
            form.setProvincia(p.getProvincia());
            form.setCanton(p.getCanton());
            form.setDistrito(p.getDistrito());
            form.setOtrasSenas(p.getOtrasSenas());
        });
        anteriores.stream().filter(Pedido::isFactura).findFirst().ifPresent(p -> {
            form.setTipoCedula(p.getTipoCedula());
            form.setCedula(p.getCedula());
            form.setNombreFactura(p.getNombreFactura());
        });
        return form;
    }

    private Regalo regalo(HttpSession session) {
        Regalo regalo = (Regalo) session.getAttribute(Regalo.SESION);
        return regalo != null ? regalo : new Regalo();
    }

    // ------------------------------------------------------------ SINPE Móvil (HU-10)
    @GetMapping("/{idPedido}/sinpe")
    public String sinpe(@PathVariable("idPedido") Integer idPedido, Model model) {
        Pedido pedido = propio(idPedido);
        if (!pedido.isEsperaComprobante()) {
            return "redirect:/pedido/" + idPedido + "/confirmacion";
        }
        if (!model.containsAttribute("comprobanteForm")) {
            ComprobanteForm form = new ComprobanteForm();
            form.setMonto(pedido.getTotal().setScale(0, RoundingMode.HALF_UP));
            model.addAttribute("comprobanteForm", form);
        }
        return mostrarSinpe(pedido, model);
    }

    @PostMapping("/{idPedido}/sinpe")
    public String registrarComprobante(@PathVariable("idPedido") Integer idPedido,
            @Valid @ModelAttribute("comprobanteForm") ComprobanteForm form, BindingResult resultado,
            Model model, RedirectAttributes redirectAttributes) {
        Pedido pedido = propio(idPedido);
        if (resultado.hasErrors()) {
            return mostrarSinpe(pedido, model);
        }
        try {
            pedidoService.registrarComprobante(usuario().getIdUsuario(), idPedido, form, urlBase());
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get("sinpe.registrado"));
            return "redirect:/pedido/" + idPedido + "/confirmacion";
        } catch (NegocioException e) {
            model.addAttribute("errorPago", mensajes.get(e.getClave(), e.getArgumentos()));
            return mostrarSinpe(pedido, model);
        }
    }

    private String mostrarSinpe(Pedido pedido, Model model) {
        model.addAttribute("pedido", pedido);
        model.addAttribute("numeroSinpe", pedidoService.getNumeroSinpe());
        return "/pedido/sinpe";
    }

    // ------------------------------------------------------------ confirmación (P8)
    @GetMapping("/{idPedido}/confirmacion")
    public String confirmacion(@PathVariable("idPedido") Integer idPedido, Model model) {
        Pedido pedido = propio(idPedido);
        if (pedido.isEsperaComprobante()) {
            return "redirect:/pedido/" + idPedido + "/sinpe";
        }
        model.addAttribute("pedido", pedido);
        return "/pedido/confirmacion";
    }

    // ------------------------------------------------------------ mis pedidos (P9, HU-12)
    @GetMapping("/listado")
    public String listado(@RequestParam(value = "ver", required = false) Integer ver, Model model) {
        List<Pedido> pedidos = pedidoService.getMisPedidos(usuario().getIdUsuario());
        Pedido seleccionado = pedidos.stream()
                .filter(p -> ver != null && p.getIdPedido().equals(ver))
                .findFirst()
                .orElse(pedidos.isEmpty() ? null : pedidos.get(0));
        model.addAttribute("pedidos", pedidos);
        model.addAttribute("seleccionado", seleccionado);
        model.addAttribute("numeroSinpe", pedidoService.getNumeroSinpe());
        return "/pedido/listado";
    }

    // ------------------------------------------------------------ comprobante electrónico (HU-11)
    @GetMapping("/{idPedido}/comprobante.pdf")
    public ResponseEntity<byte[]> comprobantePdf(@PathVariable("idPedido") Integer idPedido) {
        Pedido pedido = conComprobante(propio(idPedido));
        return archivo(comprobanteService.pdf(pedido), comprobanteService.nombreArchivo(pedido, "pdf"),
                MediaType.APPLICATION_PDF);
    }

    @GetMapping("/{idPedido}/comprobante.xml")
    public ResponseEntity<byte[]> comprobanteXml(@PathVariable("idPedido") Integer idPedido) {
        Pedido pedido = conComprobante(propio(idPedido));
        return archivo(comprobanteService.xml(pedido), comprobanteService.nombreArchivo(pedido, "xml"),
                MediaType.APPLICATION_XML);
    }

    /* El comprobante existe desde que el pago quedó aprobado o verificado */
    static Pedido conComprobante(Pedido pedido) {
        if (pedido.getClaveComprobante() == null || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return pedido;
    }

    static ResponseEntity<byte[]> archivo(byte[] contenido, String nombre, MediaType tipo) {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentType(tipo);
        cabeceras.setContentDisposition(ContentDisposition.attachment().filename(nombre).build());
        return new ResponseEntity<>(contenido, cabeceras, HttpStatus.OK);
    }

    // ------------------------------------------------------------ apoyo
    /* Un cliente solo ve sus propios pedidos: si el pedido es de otra persona, 404 */
    private Pedido propio(Integer idPedido) {
        return pedidoService.getPedido(usuario().getIdUsuario(), idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Usuario usuario() {
        return usuarioService.getUsuarioActual()
                .orElseThrow(() -> new IllegalStateException("Se requiere iniciar sesión"));
    }

    private String urlBase() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }
}
