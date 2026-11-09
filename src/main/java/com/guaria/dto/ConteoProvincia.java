package com.guaria.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Provincia y cantidad de productos, para el filtro del catálogo (HU-03).
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ConteoProvincia {

    private final String provincia;
    private final long cantidad;
}
