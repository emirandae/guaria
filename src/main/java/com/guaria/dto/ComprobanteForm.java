package com.guaria.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import lombok.Data;

/**
 * Número y monto del comprobante de una transferencia por SINPE Móvil (HU-10).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class ComprobanteForm {

    @NotBlank(message = "{sinpe.error.numero}")
    @Pattern(regexp = "^$|^\\d{6,25}$", message = "{sinpe.error.numero.formato}")
    private String numero;

    @NotNull(message = "{sinpe.error.monto}")
    @DecimalMin(value = "1", message = "{sinpe.error.monto}")
    private BigDecimal monto;
}
