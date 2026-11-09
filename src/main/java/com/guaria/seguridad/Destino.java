package com.guaria.seguridad;

/**
 * Valida las direcciones a las que se regresa después de una acción
 * (parámetro "destino"), para no redirigir a sitios externos.
 *
 * @author Emilio José Miranda Elizondo
 */
public final class Destino {

    private Destino() {
    }

    /* Solo rutas internas: empiezan con "/" pero no con "//" ni contienen "\" */
    public static boolean esSeguro(String destino) {
        return destino != null
                && destino.startsWith("/")
                && !destino.startsWith("//")
                && !destino.contains("\\")
                && !destino.contains("://")
                && !destino.contains("\r")
                && !destino.contains("\n");
    }

    public static String o(String destino, String porDefecto) {
        return esSeguro(destino) ? destino : porDefecto;
    }
}
