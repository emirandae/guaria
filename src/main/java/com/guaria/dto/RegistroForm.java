package com.guaria.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

/**
 * Datos del formulario "Crear cuenta" (HU-06). La contraseña debe tener al
 * menos 8 caracteres, una mayúscula y un número.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class RegistroForm {

    @NotBlank(message = "{registro.error.nombre}")
    @Size(max = 80, message = "{registro.error.nombre.largo}")
    private String nombre;

    /* Mismo formato que exige la base de datos (CHECK de la tabla usuario) */
    @NotBlank(message = "{registro.error.correo}")
    @Size(max = 75, message = "{registro.error.correo.formato}")
    @Pattern(regexp = "^$|^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "{registro.error.correo.formato}")
    private String correo;

    @NotBlank(message = "{registro.error.telefono}")
    @Pattern(regexp = "^$|^\\d{8}$", message = "{registro.error.telefono.formato}")
    private String telefono;

    /* Vacía solo muestra "Escribe una contraseña"; las demás reglas se revisan si hay texto */
    @ToString.Exclude
    @NotBlank(message = "{registro.error.password.vacia}")
    @Pattern(regexp = "^$|^.{8,64}$", message = "{registro.error.password.largo}")
    @Pattern(regexp = "^$|.*[A-ZÁÉÍÓÚÑ].*", message = "{registro.error.password.mayuscula}")
    @Pattern(regexp = "^$|.*\\d.*", message = "{registro.error.password.numero}")
    private String password;

    @AssertTrue(message = "{registro.error.terminos}")
    private boolean aceptaTerminos;
}
