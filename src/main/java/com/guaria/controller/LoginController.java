package com.guaria.controller;

import com.guaria.dto.RegistroForm;
import com.guaria.seguridad.Destino;
import com.guaria.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Página "Tu cuenta en Guaria" con los formularios de ingreso y de registro
 * (HU-06, HU-07). El POST de /login lo procesa Spring Security.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class LoginController {

    private final UsuarioService usuarioService;

    public LoginController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/login")
    public String login(@RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "correo", required = false) String correo,
            @RequestParam(value = "destino", required = false) String destino,
            @RequestParam(value = "motivo", required = false) String motivo,
            Model model) {
        if (usuarioService.getUsuarioActual().isPresent()) {
            return "redirect:/";
        }
        model.addAttribute("errorLogin", error);
        model.addAttribute("correoLogin", correo);
        model.addAttribute("destino", Destino.esSeguro(destino) ? destino : null);
        model.addAttribute("motivo", motivo);
        if (!model.containsAttribute("registroForm")) {
            model.addAttribute("registroForm", new RegistroForm());
        }
        return "/login";
    }

    /* Spring Security reenvía aquí cualquier petición sin permiso, sea GET o POST */
    @RequestMapping("/acceso_denegado")
    public String accesoDenegado() {
        return "/errores/403";
    }
}
