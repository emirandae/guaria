package com.guaria.service;

import com.guaria.dto.ResultadoPago;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.YearMonth;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Pasarela de pago SIMULADA para el proyecto académico (HU-10). Valida los
 * datos de la tarjeta como lo haría un banco (dígito verificador de Luhn,
 * vencimiento y código de seguridad) y aprueba el cobro, salvo con las
 * tarjetas de prueba que representan un rechazo. No se conecta con ningún
 * banco ni guarda el número de la tarjeta.
 *
 * Tarjetas de prueba:
 *   4242 4242 4242 4242 (Visa) y 5555 5555 5555 4444 (Mastercard): aprobadas
 *   4000 0000 0000 9995: fondos insuficientes
 *   4000 0000 0000 0002: el banco rechaza la tarjeta
 *   4000 0000 0000 0069: el banco reporta la tarjeta vencida
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class PasarelaPagoService {

    private static final Logger log = LoggerFactory.getLogger(PasarelaPagoService.class);

    private static final Map<String, String> RECHAZOS = Map.of(
            "4000000000009995", "pago.rechazo.fondos",
            "4000000000000002", "pago.rechazo.banco",
            "4000000000000069", "pago.rechazo.vencida");

    private final SecureRandom azar = new SecureRandom();

    /* Quita espacios y guiones: "4242 4242-4242 4242" -> "4242424242424242" */
    public static String limpiar(String numero) {
        return numero == null ? "" : numero.replaceAll("[\\s-]", "");
    }

    /* Dígito verificador de Luhn, el que usan todas las tarjetas */
    public static boolean luhnValido(String numero) {
        if (!numero.matches("\\d{13,19}")) {
            return false;
        }
        int suma = 0;
        boolean doble = false;
        for (int i = numero.length() - 1; i >= 0; i--) {
            int d = numero.charAt(i) - '0';
            if (doble) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            suma += d;
            doble = !doble;
        }
        return suma % 10 == 0;
    }

    public static String marca(String numero) {
        if (numero.startsWith("4")) {
            return "Visa";
        }
        if (numero.startsWith("34") || numero.startsWith("37")) {
            return "American Express";
        }
        if (numero.length() >= 4) {
            int cuatro = Integer.parseInt(numero.substring(0, 4));
            int dos = cuatro / 100;
            if ((dos >= 51 && dos <= 55) || (cuatro >= 2221 && cuatro <= 2720)) {
                return "Mastercard";
            }
        }
        return "Tarjeta";
    }

    /* "08/29" -> agosto de 2029; null si el formato no es MM/AA */
    public static YearMonth leerVencimiento(String texto) {
        if (texto == null || !texto.trim().matches("(0[1-9]|1[0-2])\\s*/\\s*\\d{2}")) {
            return null;
        }
        String[] partes = texto.trim().split("\\s*/\\s*");
        return YearMonth.of(2000 + Integer.parseInt(partes[1]), Integer.parseInt(partes[0]));
    }

    /* El código de seguridad tiene 4 dígitos en American Express y 3 en las demás */
    public static boolean codigoValido(String numero, String codigo) {
        int largo = marca(numero).equals("American Express") ? 4 : 3;
        return codigo != null && codigo.trim().matches("\\d{" + largo + "}");
    }

    /*
     * Envía el cobro al "banco". Se llama después de validar el formulario,
     * así que aquí solo se decide si el banco aprueba o rechaza.
     */
    public ResultadoPago cobrar(String numeroTarjeta, YearMonth vencimiento, BigDecimal monto) {
        String numero = limpiar(numeroTarjeta);
        String marca = marca(numero);
        String ultimos = numero.substring(numero.length() - 4);
        String rechazo = RECHAZOS.get(numero);
        if (rechazo == null && vencimiento.isBefore(YearMonth.now())) {
            rechazo = "pago.rechazo.vencida";
        }
        if (rechazo != null) {
            log.info("[Pasarela simulada] Cobro de {} rechazado a {} terminada en {}: {}", monto, marca, ultimos, rechazo);
            return new ResultadoPago(false, rechazo, marca, ultimos, null);
        }
        String autorizacion = String.format("%06d", azar.nextInt(1_000_000));
        log.info("[Pasarela simulada] Cobro de {} aprobado a {} terminada en {}. Autorización {}", monto, marca, ultimos,
                autorizacion);
        return new ResultadoPago(true, null, marca, ultimos, autorizacion);
    }
}
