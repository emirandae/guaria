package com.guaria.dto;

import com.guaria.domain.EstadoPedido;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Un paso de la línea de tiempo de un pedido (HU-12).
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class PasoPedido {

    private final EstadoPedido estado;
    /* Cuándo se llegó a este paso; null si todavía no */
    private final LocalDateTime fecha;
    private final boolean hecho;
    private final boolean actual;
}
