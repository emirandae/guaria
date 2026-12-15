package com.guaria.controller;

import com.guaria.dto.ResenaForm;
import com.guaria.service.NegocioException;
import com.guaria.service.ResenaService;
import com.guaria.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Publica la reseña de un producto recibido (HU-14). Requiere el rol USER
 * (ver tabla ruta).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/resena")
public class ResenaController {

    private final ResenaService resenaService;
    private final UsuarioService usuarioService;
    private final Mensajes mensajes;

    public ResenaController(ResenaService resenaService, UsuarioService usuarioService, Mensajes mensajes) {
        this.resenaService = resenaService;
        this.usuarioService = usuarioService;
        this.mensajes = mensajes;
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam("idProducto") Integer idProducto,
            @Valid @ModelAttribute("resenaForm") ResenaForm form, BindingResult resultado,
            RedirectAttributes redirectAttributes) {
        String volver = "redirect:/producto/" + idProducto + "#resenas";
        if (resultado.hasErrors()) {
            redirectAttributes.addFlashAttribute("org.springframework.validation.BindingResult.resenaForm", resultado);
            redirectAttributes.addFlashAttribute("resenaForm", form);
            return volver;
        }
        try {
            Integer idUsuario = usuarioService.getUsuarioActual()
                    .orElseThrow(() -> new IllegalStateException("Se requiere iniciar sesión"))
                    .getIdUsuario();
            resenaService.guardar(idUsuario, idProducto, form);
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get("resena.publicada"));
        } catch (NegocioException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getClave(), e.getArgumentos()));
        }
        return volver;
    }
}
