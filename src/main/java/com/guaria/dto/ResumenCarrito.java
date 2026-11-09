package com.guaria.dto;

import com.guaria.domain.CarritoItem;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Totales del carrito (HU-08). Los precios incluyen el IVA, así que el
 * subtotal sin IVA y el IVA se calculan a partir del total.
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ResumenCarrito {

    private final List<CarritoItem> items;
    /* Unidades que sí se pueden comprar */
    private final int unidades;
    private final BigDecimal total;
    private final BigDecimal subtotalSinIva;
    private final BigDecimal iva;
    private final int porcentajeIva;
    /* Lo que falta para el envío gratis (0 si ya lo tiene) */
    private final BigDecimal faltaEnvioGratis;
    /* Avance hacia el envío gratis, de 0 a 100 */
    private final int avanceEnvioGratis;
    /* Hay líneas agotadas, desactivadas o con más unidades que el stock */
    private final boolean conAvisos;

    public boolean isVacio() {
        return items == null || items.isEmpty();
    }

    public boolean isEnvioGratis() {
        return faltaEnvioGratis.signum() <= 0;
    }
}
