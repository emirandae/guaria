package com.guaria.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Entrada al panel de administración.
 *
 * @author Emilio José Miranda Elizondo
 */
@Controller
public class AdminController {

    @GetMapping({"/admin", "/admin/"})
    public String inicio() {
        return "redirect:/admin/producto/listado";
    }
}
