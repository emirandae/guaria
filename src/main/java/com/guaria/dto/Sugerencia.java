package com.guaria.dto;

/**
 * Sugerencia del buscador que se devuelve en JSON (HU-02).
 *
 * @param texto lo que se muestra
 * @param tipo  categoría, "Artesano · Guaitil" o "Región"
 * @param url   a dónde lleva
 * @author Emilio José Miranda Elizondo
 */
public record Sugerencia(String texto, String tipo, String url) {

}
