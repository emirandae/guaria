package com.guaria.dto;

import java.io.Serializable;
import lombok.Data;

/**
 * Opción "Empacar para regalo" que el cliente marca en el carrito (HU-15). Se
 * guarda en la sesión hasta que se crea el pedido.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class Regalo implements Serializable {

    private static final long serialVersionUID = 1L;

    /* Nombre del atributo en la sesión */
    public static final String SESION = "regalo";

    private boolean activo;

    private String mensaje;
}
