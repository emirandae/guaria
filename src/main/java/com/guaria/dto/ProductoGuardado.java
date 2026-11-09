package com.guaria.dto;

import com.guaria.domain.Producto;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Resultado de guardar un producto: el producto y cuántos clientes recibieron
 * el aviso de que volvió a tener stock (HU-13).
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ProductoGuardado {

    private final Producto producto;
    private final int avisosEnviados;
}
