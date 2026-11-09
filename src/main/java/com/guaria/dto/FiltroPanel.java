package com.guaria.dto;

import lombok.Data;

/**
 * Filtros del listado de productos del panel de administración (HU-16).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class FiltroPanel {

    private String texto;
    private Integer idCategoria;
    /* todos, activos o inactivos */
    private String estado = "todos";
    private boolean stockBajo;
    private int pagina = 1;

    public String getTextoLimpio() {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    /* null = todos, true = activos, false = inactivos */
    public Boolean getActivo() {
        if ("activos".equals(estado)) {
            return Boolean.TRUE;
        }
        if ("inactivos".equals(estado)) {
            return Boolean.FALSE;
        }
        return null;
    }

    public String url(int numeroPagina) {
        return Url.de("/admin/producto/listado")
                .param("texto", getTextoLimpio())
                .param("idCategoria", idCategoria)
                .param("estado", (estado != null && !"todos".equals(estado)) ? estado : null)
                .param("stockBajo", stockBajo ? "true" : null)
                .param("pagina", numeroPagina > 1 ? numeroPagina : null)
                .toString();
    }
}
