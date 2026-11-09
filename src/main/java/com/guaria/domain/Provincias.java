package com.guaria.domain;

import java.util.List;

/**
 * Las siete provincias de Costa Rica, en el orden oficial.
 *
 * @author Emilio José Miranda Elizondo
 */
public final class Provincias {

    public static final List<String> TODAS = List.of(
            "San José", "Alajuela", "Cartago", "Heredia", "Guanacaste", "Puntarenas", "Limón");

    private Provincias() {
    }

    public static boolean esValida(String provincia) {
        return provincia != null && TODAS.contains(provincia);
    }
}
