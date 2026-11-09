package com.guaria.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Indicadores de la parte superior del panel de productos (HU-16).
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class KpisPanel {

    private final long activos;
    private final long stockBajo;
    private final long agotados;
    private final long inactivos;

    public long getTotal() {
        return activos + inactivos;
    }
}
