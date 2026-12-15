package com.guaria.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cantones de cada provincia y los que forman la Gran Área Metropolitana
 * (GAM). El costo y el tiempo del envío dependen de si el cantón está en la
 * GAM (HU-09): 31 cantones de San José, Alajuela, Cartago y Heredia.
 *
 * @author Emilio José Miranda Elizondo
 */
public final class Cantones {

    public static final Map<String, List<String>> POR_PROVINCIA = new LinkedHashMap<>();

    static {
        POR_PROVINCIA.put("San José", List.of("San José", "Escazú", "Desamparados", "Puriscal", "Tarrazú",
                "Aserrí", "Mora", "Goicoechea", "Santa Ana", "Alajuelita", "Vázquez de Coronado", "Acosta",
                "Tibás", "Moravia", "Montes de Oca", "Turrubares", "Dota", "Curridabat", "Pérez Zeledón",
                "León Cortés Castro"));
        POR_PROVINCIA.put("Alajuela", List.of("Alajuela", "San Ramón", "Grecia", "San Mateo", "Atenas",
                "Naranjo", "Palmares", "Poás", "Orotina", "San Carlos", "Zarcero", "Sarchí", "Upala",
                "Los Chiles", "Guatuso", "Río Cuarto"));
        POR_PROVINCIA.put("Cartago", List.of("Cartago", "Paraíso", "La Unión", "Jiménez", "Turrialba",
                "Alvarado", "Oreamuno", "El Guarco"));
        POR_PROVINCIA.put("Heredia", List.of("Heredia", "Barva", "Santo Domingo", "Santa Bárbara",
                "San Rafael", "San Isidro", "Belén", "Flores", "San Pablo", "Sarapiquí"));
        POR_PROVINCIA.put("Guanacaste", List.of("Liberia", "Nicoya", "Santa Cruz", "Bagaces", "Carrillo",
                "Cañas", "Abangares", "Tilarán", "Nandayure", "La Cruz", "Hojancha"));
        POR_PROVINCIA.put("Puntarenas", List.of("Puntarenas", "Esparza", "Buenos Aires", "Montes de Oro",
                "Osa", "Quepos", "Golfito", "Coto Brus", "Parrita", "Corredores", "Garabito", "Monteverde",
                "Puerto Jiménez"));
        POR_PROVINCIA.put("Limón", List.of("Limón", "Pococí", "Siquirres", "Talamanca", "Matina", "Guácimo"));
    }

    /* "Provincia|Cantón" de los 31 cantones de la GAM */
    private static final Set<String> GAM = Set.of(
            "San José|San José", "San José|Escazú", "San José|Desamparados", "San José|Aserrí",
            "San José|Mora", "San José|Goicoechea", "San José|Santa Ana", "San José|Alajuelita",
            "San José|Vázquez de Coronado", "San José|Tibás", "San José|Moravia", "San José|Montes de Oca",
            "San José|Curridabat",
            "Alajuela|Alajuela", "Alajuela|Atenas", "Alajuela|Poás",
            "Cartago|Cartago", "Cartago|Paraíso", "Cartago|La Unión", "Cartago|Alvarado", "Cartago|Oreamuno",
            "Cartago|El Guarco",
            "Heredia|Heredia", "Heredia|Barva", "Heredia|Santo Domingo", "Heredia|Santa Bárbara",
            "Heredia|San Rafael", "Heredia|San Isidro", "Heredia|Belén", "Heredia|Flores", "Heredia|San Pablo");

    private Cantones() {
    }

    public static boolean existe(String provincia, String canton) {
        List<String> lista = POR_PROVINCIA.get(provincia);
        return lista != null && canton != null && lista.contains(canton);
    }

    public static boolean esGam(String provincia, String canton) {
        return GAM.contains(provincia + "|" + canton);
    }

    /*
     * Datos para el formulario de pago: {"San José":[["Escazú",true],...],...}
     * El segundo valor dice si el cantón está en la GAM.
     */
    public static String json() {
        StringBuilder sb = new StringBuilder("{");
        boolean primeraProvincia = true;
        for (Map.Entry<String, List<String>> e : POR_PROVINCIA.entrySet()) {
            if (!primeraProvincia) {
                sb.append(',');
            }
            primeraProvincia = false;
            sb.append('"').append(e.getKey()).append("\":[");
            boolean primero = true;
            for (String canton : e.getValue()) {
                if (!primero) {
                    sb.append(',');
                }
                primero = false;
                sb.append("[\"").append(canton).append("\",").append(esGam(e.getKey(), canton)).append(']');
            }
            sb.append(']');
        }
        return sb.append('}').toString();
    }
}
