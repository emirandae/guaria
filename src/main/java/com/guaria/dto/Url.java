package com.guaria.dto;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Arma direcciones internas con parámetros codificados:
 * Url.de("/catalogo").param("q", "San José").toString() -> "/catalogo?q=San+Jos%C3%A9"
 *
 * @author Emilio José Miranda Elizondo
 */
public final class Url {

    private final StringBuilder texto;
    private boolean primero = true;

    private Url(String ruta) {
        this.texto = new StringBuilder(ruta);
    }

    public static Url de(String ruta) {
        return new Url(ruta);
    }

    /* Agrega el parámetro si el valor no es nulo */
    public Url param(String nombre, Object valor) {
        if (valor != null) {
            texto.append(primero ? '?' : '&')
                    .append(nombre)
                    .append('=')
                    .append(URLEncoder.encode(String.valueOf(valor), StandardCharsets.UTF_8));
            primero = false;
        }
        return this;
    }

    @Override
    public String toString() {
        return texto.toString();
    }
}
