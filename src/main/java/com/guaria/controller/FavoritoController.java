package com.guaria.controller;

import com.guaria.domain.Usuario;
import com.guaria.seguridad.Destino;
import com.guaria.service.FavoritoService;
import com.guaria.service.UsuarioService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Lista de favoritos (HU-13). Requiere el rol USER (ver tabla ruta); si no
 * hay sesión, el corazón lleva a la página de ingreso.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/favorito")
public class FavoritoController {

    private final FavoritoService favoritoService;
    private final UsuarioService usuarioService;
    private final Mensajes mensajes;

    public FavoritoController(FavoritoService favoritoService, UsuarioService usuarioService, Mensajes mensajes) {
        this.favoritoService = favoritoService;
        this.usuarioService = usuarioService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        model.addAttribute("favoritos", favoritoService.getFavoritos(idUsuario()));
        return "/favorito/listado";
    }

    /* Corazón sin JavaScript: se guarda y se regresa a la misma página */
    @PostMapping("/alternar")
    public String alternar(@RequestParam("idProducto") Integer idProducto,
            @RequestParam(value = "destino", required = false) String destino,
            RedirectAttributes redirectAttributes) {
        try {
            boolean agregado = favoritoService.alternar(idUsuario(), idProducto);
            redirectAttributes.addFlashAttribute("todoOk",
                    mensajes.get(agregado ? "favorito.agregado" : "favorito.quitado"));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:" + Destino.o(destino, "/favorito/listado");
    }

    /* Corazón con JavaScript: responde en JSON y la página no se recarga */
    @PostMapping(value = "/alternar", headers = "X-Requested-With=fetch")
    @ResponseBody
    public Map<String, Object> alternarJson(@RequestParam("idProducto") Integer idProducto) {
        Map<String, Object> respuesta = new LinkedHashMap<>();
        try {
            boolean agregado = favoritoService.alternar(idUsuario(), idProducto);
            respuesta.put("favorito", agregado);
            respuesta.put("mensaje", mensajes.get(agregado ? "favorito.agregado" : "favorito.quitado"));
        } catch (IllegalArgumentException e) {
            respuesta.put("error", mensajes.get(e.getMessage()));
        }
        return respuesta;
    }

    private Integer idUsuario() {
        return usuarioService.getUsuarioActual()
                .map(Usuario::getIdUsuario)
                .orElseThrow(() -> new IllegalStateException("Se requiere iniciar sesión"));
    }
}
