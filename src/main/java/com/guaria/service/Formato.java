package com.guaria.service;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Formatos que usan las vistas: ${@formato.colones(p.precio)} -> "₡12 000".
 * Los nombres de los meses y los días se escriben aquí para que el resultado
 * no dependa de la configuración regional de la máquina.
 *
 * @author Emilio José Miranda Elizondo
 */
@Component("formato")
public class Formato {

    private static final Locale ES_CR = Locale.forLanguageTag("es-CR");
    private static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
        "agosto", "setiembre", "octubre", "noviembre", "diciembre"};
    private static final String[] MESES_CORTOS = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "set",
        "oct", "nov", "dic"};
    private static final String[] DIAS = {"lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"};

    /* "₡12 000": colones sin decimales, con espacio fijo como separador de miles */
    public String colones(Number monto) {
        if (monto == null) {
            return "";
        }
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(ES_CR);
        simbolos.setGroupingSeparator(' ');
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

    /* "12 de octubre de 2026" */
    public String fecha(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.getDayOfMonth() + " de " + MESES[fecha.getMonthValue() - 1] + " de " + fecha.getYear();
    }

    /* "12 oct 2026" */
    public String fechaCorta(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.getDayOfMonth() + " " + MESES_CORTOS[fecha.getMonthValue() - 1] + " " + fecha.getYear();
    }

    /* "8 oct" */
    public String diaMes(LocalDateTime fecha) {
        return fecha == null ? "" : fecha.getDayOfMonth() + " " + MESES_CORTOS[fecha.getMonthValue() - 1];
    }

    /* "8 oct" para una fecha sin hora */
    public String diaMes(LocalDate fecha) {
        return fecha == null ? "" : fecha.getDayOfMonth() + " " + MESES_CORTOS[fecha.getMonthValue() - 1];
    }

    /* "miércoles 14 de octubre" */
    public String dia(LocalDate fecha) {
        return fecha == null ? "" : DIAS[fecha.getDayOfWeek().getValue() - 1] + " " + fecha.getDayOfMonth() + " de "
                + MESES[fecha.getMonthValue() - 1];
    }

    /* "15 dic, 9:40 a. m." */
    public String fechaHora(LocalDateTime fecha) {
        if (fecha == null) {
            return "";
        }
        int hora = fecha.getHour() % 12 == 0 ? 12 : fecha.getHour() % 12;
        return diaMes(fecha) + ", " + hora + ":" + String.format("%02d", fecha.getMinute())
                + (fecha.getHour() < 12 ? " a. m." : " p. m.");
    }
}
