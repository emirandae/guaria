package com.guaria.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Respuesta del banco a un cobro con tarjeta (HU-10). Si se rechaza, "motivo"
 * es la clave del mensaje que ve el cliente.
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ResultadoPago {

    private final boolean aprobado;
    private final String motivo;
    private final String marca;
    private final String ultimos;
    /* Código de autorización del banco, solo si se aprobó */
    private final String autorizacion;
}
