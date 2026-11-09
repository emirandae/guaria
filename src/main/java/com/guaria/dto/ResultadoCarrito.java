package com.guaria.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Resultado de agregar o cambiar una cantidad en el carrito (HU-08).
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ResultadoCarrito {

    public enum Estado {
        AGREGADO, LIMITADO, AGOTADO, NO_DISPONIBLE, ELIMINADO
    }

    private final Estado estado;
    private final String producto;
    /* Cantidad que quedó en el carrito */
    private final int cantidad;
    /* Unidades que hay en bodega */
    private final int disponibles;
}
