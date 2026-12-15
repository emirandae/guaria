package com.guaria.domain;

/**
 * Estados de un pedido (HU-12, HU-17). Un pago con tarjeta aprobado pasa de
 * RECIBIDO a PAGADO en el mismo momento; un pago por SINPE Móvil pasa antes por
 * PAGO_EN_REVISION hasta que la tienda verifica el comprobante.
 *
 * @author Emilio José Miranda Elizondo
 */
public enum EstadoPedido {

    RECIBIDO, PAGO_EN_REVISION, PAGADO, EN_PREPARACION, ENVIADO, ENTREGADO, CANCELADO;

    /* Clave del texto en messages.properties: pedido.estado.PAGADO -> "Pagado" */
    public String getClave() {
        return "pedido.estado." + name();
    }

    /* Clase CSS de la insignia: g-estado--pago-en-revision */
    public String getCss() {
        return "g-estado--" + name().toLowerCase().replace('_', '-');
    }

    /* El pago ya se aprobó o se verificó */
    public boolean isPagado() {
        return this == PAGADO || this == EN_PREPARACION || this == ENVIADO || this == ENTREGADO;
    }
}
