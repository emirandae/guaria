package com.guaria.controller;

import com.guaria.domain.Usuario;
import com.guaria.service.UsuarioService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Usuarios y roles. Solo el rol ADMIN puede entrar (ver tabla ruta).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/admin/usuario")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;
    private final Mensajes mensajes;

    public AdminUsuarioController(UsuarioService usuarioService, Mensajes mensajes) {
        this.usuarioService = usuarioService;
        this.mensajes = mensajes;
    }

    @GetMapping("/listado")
    public String listado(Model model) {
        model.addAttribute("usuarios", usuarioService.getUsuarios());
        model.addAttribute("roles", usuarioService.getRoles());
        model.addAttribute("seccion", "usuarios");
        return "/admin/usuario/listado";
    }

    @PostMapping("/roles")
    public String roles(@RequestParam("idUsuario") Integer idUsuario,
            @RequestParam(value = "roles", required = false) List<String> roles,
            Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            usuarioService.actualizarRoles(idUsuario, roles, authentication.getName());
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get("usuario.roles.actualizados"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:/admin/usuario/listado";
    }

    @PostMapping("/estado")
    public String estado(@RequestParam("idUsuario") Integer idUsuario, Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            Usuario usuario = usuarioService.alternarActivo(idUsuario, authentication.getName());
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get(
                    usuario.isActivo() ? "usuario.activado" : "usuario.desactivado", usuario.getNombre()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:/admin/usuario/listado";
    }

    @PostMapping("/desbloquear")
    public String desbloquear(@RequestParam("idUsuario") Integer idUsuario, RedirectAttributes redirectAttributes) {
        try {
            usuarioService.desbloquear(idUsuario);
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get("usuario.desbloqueado"));
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", mensajes.get(e.getMessage()));
        }
        return "redirect:/admin/usuario/listado";
    }
}
