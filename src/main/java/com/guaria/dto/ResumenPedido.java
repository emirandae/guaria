package com.guaria.dto;

import com.guaria.domain.CarritoItem;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Totales que se muestran en "Entrega y pago" (HU-09, HU-15): productos,
 * empaque para regalo, envío y total con el IVA incluido.
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ResumenPedido {

    private final List<CarritoItem> items;
    private final int unidades;
    private final BigDecimal totalProductos;
    private final BigDecimal costoRegalo;
    private final CotizacionEnvio envio;
    private final BigDecimal total;
    private final BigDecimal iva;
    private final int porcentajeIva;
}
