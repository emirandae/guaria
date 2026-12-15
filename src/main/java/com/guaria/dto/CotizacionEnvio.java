package com.guaria.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Costo y tiempo de una entrega (HU-09): ₡2 500 en la GAM, ₡3 500 fuera de
 * ella, gratis en compras sobre ₡40 000 y ₡0 si se retira en Sarchí.
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class CotizacionEnvio {

    private final BigDecimal costo;
    private final boolean retiro;
    private final boolean enGam;
    /* La compra superó el monto para el envío gratis */
    private final boolean gratis;
    /* Días hábiles estimados: 2–3 en la GAM, 3–5 fuera, 1 para retiro */
    private final int diasDesde;
    private final int diasHasta;
    /* Se eligió un cantón válido (para un envío) */
    private final boolean completa;
}
