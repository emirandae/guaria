package com.guaria.dto;

import com.guaria.domain.Pedido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

/**
 * Formulario de "Entrega y pago" (HU-09, HU-10, HU-11, HU-15). Los campos que
 * dependen de una opción (la dirección si es envío, la tarjeta si se paga con
 * tarjeta, la cédula si se pide factura) se validan en PedidoService.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class PagoForm {

    // ------------------------------------------------------------ 1. Entrega (HU-09)
    @NotNull(message = "{pago.error.entrega}")
    private Pedido.MetodoEntrega metodoEntrega = Pedido.MetodoEntrega.ENVIO;

    @NotBlank(message = "{pago.error.destinatario}")
    @Size(max = 80, message = "{pago.error.destinatario}")
    private String destinatario;

    @NotBlank(message = "{registro.error.telefono}")
    @Pattern(regexp = "^$|^\\d{8}$", message = "{registro.error.telefono.formato}")
    private String telefono;

    private String provincia;

    private String canton;

    @Size(max = 50, message = "{pago.error.distrito}")
    private String distrito;

    @Size(max = 255, message = "{pago.error.senas.largo}")
    private String otrasSenas;

    // ------------------------------------------------------------ 2. Pago (HU-10)
    @NotNull(message = "{pago.error.metodo}")
    private Pedido.MetodoPago metodoPago = Pedido.MetodoPago.TARJETA;

    /* Los datos de la tarjeta solo viajan al banco: nunca se guardan ni se muestran en el log */
    @ToString.Exclude
    private String numeroTarjeta;

    @ToString.Exclude
    private String nombreTarjeta;

    @ToString.Exclude
    private String vencimiento;

    @ToString.Exclude
    private String codigoSeguridad;

    // ------------------------------------------------------------ 3. Comprobante electrónico (HU-11)
    private boolean quiereFactura;

    private Pedido.TipoCedula tipoCedula = Pedido.TipoCedula.FISICA;

    private String cedula;

    @Size(max = 100, message = "{pago.error.nombreFactura}")
    private String nombreFactura;

    public boolean isEnvio() {
        return metodoEntrega == Pedido.MetodoEntrega.ENVIO;
    }

    public boolean isTarjeta() {
        return metodoPago == Pedido.MetodoPago.TARJETA;
    }

    /* "1-1234-0567" -> "112340567" */
    public String getCedulaLimpia() {
        return cedula == null ? "" : cedula.replaceAll("[^0-9]", "");
    }

    /* Borra los datos de la tarjeta antes de volver a mostrar el formulario */
    public void olvidarTarjeta() {
        numeroTarjeta = null;
        codigoSeguridad = null;
    }
}
