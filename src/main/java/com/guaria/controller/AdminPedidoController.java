package com.guaria.controller;

import com.guaria.domain.EstadoPedido;
import com.guaria.domain.Pedido;
import com.guaria.dto.Url;
import com.guaria.service.ComprobanteService;
import com.guaria.service.NegocioException;
import com.guaria.service.PedidoService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Panel de pedidos (HU-17): filtro por estado con los pagos en revisión
 * primero, verificación de los pagos por SINPE Móvil, avance de los estados
 * con número de guía y comprobante del paquete sin precios para los regalos
 * (HU-15). Requiere el rol VENDEDOR (ver tabla ruta).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/admin/pedido")
public class AdminPedidoController {

    private final PedidoService pedidoService;
    private final ComprobanteService comprobanteService;
    private final Mensajes mensajes;

    public AdminPedidoController(PedidoService pedidoService, ComprobanteService comprobanteService, Mensajes mensajes) {
        this.pedidoService = pedidoService;
        this.comprobanteService = comprobanteService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(@RequestParam(value = "estado", required = false) EstadoPedido estado,
            @RequestParam(value = "ver", required = false) Integer ver, Model model) {
        // Antes de mostrar el panel se cancelan los pagos SINPE que vencieron
        pedidoService.cancelarVencidos();
        List<Pedido> pedidos = pedidoService.getPanel(estado);
        Map<EstadoPedido, Long> conteos = pedidoService.getConteos();
        Pedido seleccionado = ver != null
                ? pedidoService.getPedidoAdmin(ver).orElse(null)
                : (pedidos.isEmpty() ? null : pedidos.get(0));
        model.addAttribute("pedidos", pedidos);
        model.addAttribute("conteos", conteos);
        model.addAttribute("total", conteos.values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("estadoFiltro", estado);
        model.addAttribute("estados", EstadoPedido.values());
        model.addAttribute("seleccionado", seleccionado);
        model.addAttribute("enRevision", conteos.get(EstadoPedido.PAGO_EN_REVISION));
        model.addAttribute("seccion", "pedidos");
        return "/admin/pedido/listado";
    }

    @PostMapping("/confirmar")
    public String confirmar(@RequestParam("idPedido") Integer idPedido,
            @RequestParam(value = "estado", required = false) EstadoPedido estado, RedirectAttributes ra) {
        return accion(idPedido, estado, ra, "admin.pedido.confirmado", id -> pedidoService.confirmarPago(id, urlBase()));
    }

    @PostMapping("/rechazar")
    public String rechazar(@RequestParam("idPedido") Integer idPedido, @RequestParam(value = "motivo", required = false) String motivo,
            @RequestParam(value = "estado", required = false) EstadoPedido estado, RedirectAttributes ra) {
        return accion(idPedido, estado, ra, "admin.pedido.rechazado", id -> pedidoService.rechazarPago(id, motivo, urlBase()));
    }

    @PostMapping("/preparar")
    public String preparar(@RequestParam("idPedido") Integer idPedido,
            @RequestParam(value = "estado", required = false) EstadoPedido estado, RedirectAttributes ra) {
        return accion(idPedido, estado, ra, "admin.pedido.preparando", id -> pedidoService.preparar(id, urlBase()));
    }

    @PostMapping("/enviar")
    public String enviar(@RequestParam("idPedido") Integer idPedido, @RequestParam(value = "guia", required = false) String guia,
            @RequestParam(value = "estado", required = false) EstadoPedido estado, RedirectAttributes ra) {
        return accion(idPedido, estado, ra, "admin.pedido.enviado", id -> pedidoService.enviar(id, guia, urlBase()));
    }

    @PostMapping("/entregar")
    public String entregar(@RequestParam("idPedido") Integer idPedido,
            @RequestParam(value = "estado", required = false) EstadoPedido estado, RedirectAttributes ra) {
        return accion(idPedido, estado, ra, "admin.pedido.entregado", id -> pedidoService.entregar(id, urlBase()));
    }

    /* Ejecuta la acción, avisa el resultado y vuelve al mismo filtro con el pedido abierto */
    private String accion(Integer idPedido, EstadoPedido estado, RedirectAttributes ra, String claveExito,
            Function<Integer, Pedido> paso) {
        try {
            Pedido pedido = paso.apply(idPedido);
            ra.addFlashAttribute("todoOk", mensajes.get(claveExito, pedido.getCodigo()));
        } catch (NegocioException e) {
            ra.addFlashAttribute("error", mensajes.get(e.getClave(), e.getArgumentos()));
        }
        return "redirect:" + Url.de("/admin/pedido/listado").param("estado", estado).param("ver", idPedido);
    }

    /* Comprobante que va dentro del paquete: si es un regalo no muestra precios (HU-15) */
    @GetMapping("/{idPedido}/paquete")
    public String paquete(@PathVariable("idPedido") Integer idPedido, Model model) {
        Pedido pedido = pedidoService.getPedidoAdmin(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("pedido", pedido);
        return "/admin/pedido/paquete";
    }

    @GetMapping("/{idPedido}/comprobante.pdf")
    public ResponseEntity<byte[]> comprobantePdf(@PathVariable("idPedido") Integer idPedido) {
        Pedido pedido = PedidoController.conComprobante(pedidoService.getPedidoAdmin(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return PedidoController.archivo(comprobanteService.pdf(pedido), comprobanteService.nombreArchivo(pedido, "pdf"),
                MediaType.APPLICATION_PDF);
    }

    @GetMapping("/{idPedido}/comprobante.xml")
    public ResponseEntity<byte[]> comprobanteXml(@PathVariable("idPedido") Integer idPedido) {
        Pedido pedido = PedidoController.conComprobante(pedidoService.getPedidoAdmin(idPedido)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return PedidoController.archivo(comprobanteService.xml(pedido), comprobanteService.nombreArchivo(pedido, "xml"),
                MediaType.APPLICATION_XML);
    }

    private String urlBase() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }
}
