package com.guaria.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Calificación de un producto comprado (HU-14): de 1 a 5 estrellas y un
 * comentario opcional de hasta 500 caracteres.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class ResenaForm {

    @NotNull(message = "{resena.error.estrellas}")
    @Min(value = 1, message = "{resena.error.estrellas}")
    @Max(value = 5, message = "{resena.error.estrellas}")
    private Integer estrellas;

    @Size(max = 500, message = "{resena.error.comentario}")
    private String comentario;
}
