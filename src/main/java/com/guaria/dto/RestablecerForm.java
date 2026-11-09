package com.guaria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.ToString;

/**
 * Formulario para elegir una contraseña nueva desde el enlace de recuperación
 * (HU-07). Usa las mismas reglas que el registro.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class RestablecerForm {

    @NotBlank
    private String token;

    @ToString.Exclude
    @NotBlank(message = "{registro.error.password.vacia}")
    @Pattern(regexp = "^$|^.{8,64}$", message = "{registro.error.password.largo}")
    @Pattern(regexp = "^$|.*[A-ZÁÉÍÓÚÑ].*", message = "{registro.error.password.mayuscula}")
    @Pattern(regexp = "^$|.*\\d.*", message = "{registro.error.password.numero}")
    private String password;

    @ToString.Exclude
    @NotBlank(message = "{restablecer.error.confirmacion}")
    private String confirmacion;
}
