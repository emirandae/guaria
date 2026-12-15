package com.guaria.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Promedio, cantidad y distribución de las reseñas de un producto (HU-14).
 *
 * @author Emilio José Miranda Elizondo
 */
@Getter
@AllArgsConstructor
public class ResumenResenas {

    /* "4,7" */
    private final String promedioTexto;
    /* Estrellas llenas para el ícono (redondeo) */
    private final int estrellas;
    private final long total;
    /* Cantidad de reseñas con 5, 4, 3, 2 y 1 estrellas (en ese orden) */
    private final long[] cantidades;

    public boolean isVacio() {
        return total == 0;
    }

    /* Ancho de la barra de cada fila, de 0 a 100 */
    public long porcentaje(int fila) {
        return total == 0 ? 0 : Math.round(cantidades[fila] * 100.0 / total);
    }
}
