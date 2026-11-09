package com.guaria.service;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Formatos que usan las vistas: ${@formato.colones(p.precio)} -> "₡12 000".
 *
 * @author Emilio José Miranda Elizondo
 */
@Component("formato")
public class Formato {

    private static final Locale ES_CR = Locale.forLanguageTag("es-CR");

    /* "₡12 000": colones sin decimales, con espacio fijo como separador de miles */
    public String colones(Number monto) {
        if (monto == null) {
            return "";
        }
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(ES_CR);
        simbolos.setGroupingSeparator('\u00A0');
        DecimalFormat formato = new DecimalFormat("#,##0", simbolos);
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return "₡" + formato.format(monto);
    }

    /* "Marzo de 2025" */
    public String mesAnio(LocalDateTime fecha) {
        if (fecha == null) {
            return "";
        }
        String texto = fecha.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ES_CR));
        return texto.substring(0, 1).toUpperCase(ES_CR) + texto.substring(1);
    }
}
