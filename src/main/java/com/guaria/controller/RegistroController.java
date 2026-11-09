package com.guaria.controller;

import com.guaria.dto.RegistroForm;
import com.guaria.dto.RestablecerForm;
import com.guaria.dto.Url;
import com.guaria.service.CorreoService;
import com.guaria.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Registro con verificación por correo (HU-06) y recuperación de la
 * contraseña con un enlace que vence en 30 minutos (HU-07).
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
@RequestMapping("/registro")
public class RegistroController {

    private final UsuarioService usuarioService;
    private final CorreoService correoService;
    private final Mensajes mensajes;

    public RegistroController(UsuarioService usuarioService, CorreoService correoService, Mensajes mensajes) {
        this.usuarioService = usuarioService;
        this.correoService = correoService;
        this.mensajes = mensajes;
    }

    // ------------------------------------------------------------ crear cuenta
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("registroForm") RegistroForm form, BindingResult result,
            Model model, RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("correo") && usuarioService.existeCorreo(form.getCorreo())) {
            result.rejectValue("correo", "registro.error.correo.existe");
            model.addAttribute("correoRegistrado", true);
        }
        if (result.hasErrors()) {
            return "/login";
        }
        String token;
        try {
            token = usuarioService.registrar(form);
        } catch (IllegalStateException e) {
            // Otro registro con el mismo correo entró justo antes
            result.rejectValue("correo", "registro.error.correo.existe");
            model.addAttribute("correoRegistrado", true);
            return "/login";
        }
        String correo = UsuarioService.normalizarCorreo(form.getCorreo());
        String enlace = urlBase() + "/registro/activar/" + token;
        boolean enviado = correoService.enviar(correo,
                mensajes.get("correo.activacion.asunto"),
                mensajes.get("correo.activacion.texto", form.getNombre().trim(), enlace));
        redirectAttributes.addFlashAttribute("correoRegistro", correo);
        if (!enviado) {
            redirectAttributes.addFlashAttribute("enlaceDemo", enlace);
        }
        return "redirect:/registro/verificar";
    }

    /* "Revisa tu correo" */
    @GetMapping("/verificar")
    public String verificar(Model model) {
        if (!model.containsAttribute("correoRegistro")) {
            return "redirect:/login";
        }
        return "/registro/verificar";
    }

    @PostMapping("/reenviar")
    public String reenviar(@RequestParam("correo") String correo, RedirectAttributes redirectAttributes) {
        Optional<String> token = usuarioService.reenviarActivacion(correo);
        redirectAttributes.addFlashAttribute("correoRegistro", UsuarioService.normalizarCorreo(correo));
        redirectAttributes.addFlashAttribute("todoOk", mensajes.get("registro.reenviado"));
        if (token.isPresent()) {
            String enlace = urlBase() + "/registro/activar/" + token.get();
            Optional<String> nombre = usuarioService.getPorCorreo(correo).map(u -> u.getPrimerNombre());
            boolean enviado = correoService.enviar(UsuarioService.normalizarCorreo(correo),
                    mensajes.get("correo.activacion.asunto"),
                    mensajes.get("correo.activacion.texto", nombre.orElse(""), enlace));
            if (!enviado) {
                redirectAttributes.addFlashAttribute("enlaceDemo", enlace);
            }
        }
        return "redirect:/registro/verificar";
    }

    /* Enlace del correo de verificación */
    @GetMapping("/activar/{token}")
    public String activar(@PathVariable("token") String token, RedirectAttributes redirectAttributes) {
        Optional<String> correo = usuarioService.activar(token);
        if (correo.isPresent()) {
            redirectAttributes.addFlashAttribute("todoOk", mensajes.get("registro.activada"));
            return "redirect:" + Url.de("/login").param("correo", correo.get());
        }
        redirectAttributes.addFlashAttribute("error", mensajes.get("registro.enlace.invalido"));
        return "redirect:/login";
    }

    // ------------------------------------------------------------ recuperar contraseña
    @GetMapping("/recordar")
    public String recordar() {
        return "/registro/recordar";
    }

    @PostMapping("/recordar")
    public String enviarRecordatorio(@RequestParam("correo") String correo, RedirectAttributes redirectAttributes) {
        if (correo == null || correo.isBlank()) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("registro.error.correo"));
            return "redirect:/registro/recordar";
        }
        Optional<String> token = usuarioService.crearTokenRecuperacion(correo);
        if (token.isPresent()) {
            String enlace = urlBase() + "/registro/restablecer/" + token.get();
            String nombre = usuarioService.getPorCorreo(correo).map(u -> u.getPrimerNombre()).orElse("");
            boolean enviado = correoService.enviar(UsuarioService.normalizarCorreo(correo),
                    mensajes.get("correo.recuperacion.asunto"),
                    mensajes.get("correo.recuperacion.texto", nombre, enlace));
            if (!enviado) {
                redirectAttributes.addFlashAttribute("enlaceDemo", enlace);
            }
        }
        // El mensaje es el mismo exista o no la cuenta, para no revelar qué correos están registrados
        redirectAttributes.addFlashAttribute("recordatorioEnviado", true);
        redirectAttributes.addFlashAttribute("correoRecordatorio", correo.trim());
        return "redirect:/registro/recordar";
    }

    /* Enlace del correo de recuperación */
    @GetMapping("/restablecer/{token}")
    public String restablecer(@PathVariable("token") String token, Model model, RedirectAttributes redirectAttributes) {
        if (!usuarioService.esTokenRecuperacionValido(token)) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("registro.enlace.vencido"));
            return "redirect:/registro/recordar";
        }
        RestablecerForm form = new RestablecerForm();
        form.setToken(token);
        model.addAttribute("restablecerForm", form);
        return "/registro/restablecer";
    }

    @PostMapping("/restablecer")
    public String guardarPassword(@Valid @ModelAttribute("restablecerForm") RestablecerForm form, BindingResult result,
            RedirectAttributes redirectAttributes) {
        if (!result.hasFieldErrors("confirmacion") && form.getPassword() != null
                && !form.getPassword().equals(form.getConfirmacion())) {
            result.rejectValue("confirmacion", "restablecer.error.distintas");
        }
        if (result.hasErrors()) {
            return "/registro/restablecer";
        }
        if (!usuarioService.restablecer(form.getToken(), form.getPassword())) {
            redirectAttributes.addFlashAttribute("error", mensajes.get("registro.enlace.vencido"));
            return "redirect:/registro/recordar";
        }
        redirectAttributes.addFlashAttribute("todoOk", mensajes.get("restablecer.listo"));
        return "redirect:/login";
    }

    private String urlBase() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }
}
