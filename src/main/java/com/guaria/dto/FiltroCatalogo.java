package com.guaria.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * Parámetros del catálogo que llegan en la dirección: categoría, búsqueda,
 * provincias, rango de precio, disponibilidad, orden y página (HU-01 a HU-03).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class FiltroCatalogo {

    public static final int MINIMO_BUSQUEDA = 2;

    private String categoria;
    private String q;
    private List<String> provincia = new ArrayList<>();
    private BigDecimal min;
    private BigDecimal max;
    private boolean disponible;
    private String orden = "novedad";
    private int pagina = 1;

    /* Texto de búsqueda sin espacios sobrantes, o null si no hay */
    public String getTexto() {
        return (q == null || q.isBlank()) ? null : q.trim();
    }

    /* Se escribió algo pero tiene menos de 2 caracteres (HU-02) */
    public boolean isBusquedaCorta() {
        String texto = getTexto();
        return texto != null && texto.length() < MINIMO_BUSQUEDA;
    }

    /* La búsqueda tiene al menos 2 caracteres y se aplica */
    public boolean isBuscando() {
        String texto = getTexto();
        return texto != null && texto.length() >= MINIMO_BUSQUEDA;
    }

    public boolean tieneProvincia(String nombre) {
        return provincia != null && provincia.contains(nombre);
    }

    /* Hay filtros aplicados además de la categoría y la búsqueda */
    public boolean isConFiltros() {
        return (provincia != null && !provincia.isEmpty()) || min != null || max != null || disponible;
    }

    /* Dirección del catálogo con todos los filtros actuales y la página indicada */
    public String url(int numeroPagina) {
        Url url = base();
        if (provincia != null) {
            for (String p : provincia) {
                url.param("provincia", p);
            }
        }
        url.param("min", min == null ? null : min.stripTrailingZeros().toPlainString());
        url.param("max", max == null ? null : max.stripTrailingZeros().toPlainString());
        url.param("disponible", disponible ? "true" : null);
        url.param("orden", (orden != null && !"novedad".equals(orden)) ? orden : null);
        url.param("pagina", numeroPagina > 1 ? numeroPagina : null);
        return url.toString();
    }

    /* "Limpiar filtros": conserva la categoría y la búsqueda (HU-03) */
    public String getUrlLimpia() {
        return base().toString();
    }

    private Url base() {
        return Url.de("/catalogo")
                .param("categoria", (categoria != null && !categoria.isBlank()) ? categoria : null)
                .param("q", getTexto());
    }
}
