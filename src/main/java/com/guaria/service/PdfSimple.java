package com.guaria.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Generador de PDF mínimo, sin librerías externas, para la representación
 * gráfica de la factura y del tiquete electrónico (HU-11). Escribe texto con
 * las fuentes estándar Helvetica y Helvetica-Bold (codificación WinAnsi, que
 * incluye las tildes y la ñ), líneas y rectángulos de color, en páginas tamaño
 * carta. Las coordenadas están en puntos y se miden desde la esquina superior
 * izquierda de la página.
 *
 * @author Emilio José Miranda Elizondo
 */
public class PdfSimple {

    public static final float ANCHO = 612;
    public static final float ALTO = 792;

    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    /* Anchos de Helvetica (en milésimas del tamaño de letra) para los caracteres 32 a 126 */
    private static final int[] ANCHOS = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};

    private final List<ByteArrayOutputStream> paginas = new ArrayList<>();
    private ByteArrayOutputStream actual;
    private final String titulo;

    public PdfSimple(String titulo) {
        this.titulo = titulo;
        nuevaPagina();
    }

    public final void nuevaPagina() {
        actual = new ByteArrayOutputStream();
        paginas.add(actual);
    }

    public void texto(float x, float y, String texto, boolean negrita, float tamano, int r, int g, int b) {
        escribir(String.format(Locale.US, "BT /%s %.1f Tf %.3f %.3f %.3f rg %.2f %.2f Td (",
                negrita ? "F2" : "F1", tamano, r / 255f, g / 255f, b / 255f, x, ALTO - y));
        escribirBytes(escapar(texto));
        escribir(") Tj ET\n");
    }

    public void texto(float x, float y, String texto, boolean negrita, float tamano) {
        texto(x, y, texto, negrita, tamano, 31, 26, 31);
    }

    /* Texto alineado a la derecha: termina en xDerecha */
    public void textoDerecha(float xDerecha, float y, String texto, boolean negrita, float tamano) {
        texto(xDerecha - ancho(texto, tamano), y, texto, negrita, tamano);
    }

    public void linea(float x1, float y1, float x2, float y2, float grosor, int gris) {
        escribir(String.format(Locale.US, "%.2f w %.3f G %.2f %.2f m %.2f %.2f l S\n",
                grosor, gris / 255f, x1, ALTO - y1, x2, ALTO - y2));
    }

    /* Rectángulo relleno; (x, y) es la esquina superior izquierda */
    public void rectangulo(float x, float y, float ancho, float alto, int r, int g, int b) {
        escribir(String.format(Locale.US, "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f\n",
                r / 255f, g / 255f, b / 255f, x, ALTO - y - alto, ancho, alto));
    }

    /* Ancho aproximado del texto en puntos (sirve para alinear y para partir líneas) */
    public float ancho(String texto, float tamano) {
        float total = 0;
        for (char c : sinTildes(texto).toCharArray()) {
            total += (c >= 32 && c <= 126) ? ANCHOS[c - 32] : 556;
        }
        return total * tamano / 1000f;
    }

    /* Parte un texto largo en líneas que caben en el ancho dado */
    public List<String> partir(String texto, float anchoMaximo, float tamano) {
        List<String> lineas = new ArrayList<>();
        StringBuilder linea = new StringBuilder();
        for (String palabra : texto.split("\\s+")) {
            String prueba = linea.length() == 0 ? palabra : linea + " " + palabra;
            if (ancho(prueba, tamano) > anchoMaximo && linea.length() > 0) {
                lineas.add(linea.toString());
                linea = new StringBuilder(palabra);
            } else {
                linea = new StringBuilder(prueba);
            }
        }
        if (linea.length() > 0) {
            lineas.add(linea.toString());
        }
        return lineas;
    }

    public byte[] generar() {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> posiciones = new ArrayList<>();
        int paginasTotal = paginas.size();
        int primeraPagina = 5;
        int info = primeraPagina + paginasTotal * 2;

        agregar(pdf, "%PDF-1.4\n%âãÏÓ\n".getBytes(StandardCharsets.ISO_8859_1));
        // 1: catálogo, 2: páginas, 3 y 4: fuentes
        objeto(pdf, posiciones, "<< /Type /Catalog /Pages 2 0 R >>");
        StringBuilder hijos = new StringBuilder();
        for (int i = 0; i < paginasTotal; i++) {
            hijos.append(primeraPagina + i * 2).append(" 0 R ");
        }
        objeto(pdf, posiciones, "<< /Type /Pages /Kids [" + hijos.toString().trim() + "] /Count " + paginasTotal + " >>");
        objeto(pdf, posiciones, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        objeto(pdf, posiciones, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        for (int i = 0; i < paginasTotal; i++) {
            int contenido = primeraPagina + i * 2 + 1;
            objeto(pdf, posiciones, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contenido + " 0 R >>");
            byte[] flujo = paginas.get(i).toByteArray();
            posiciones.add(pdf.size());
            agregar(pdf, (contenido + " 0 obj\n<< /Length " + flujo.length + " >>\nstream\n")
                    .getBytes(StandardCharsets.ISO_8859_1));
            agregar(pdf, flujo);
            agregar(pdf, "\nendstream\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        }
        posiciones.add(pdf.size());
        agregar(pdf, (info + " 0 obj\n<< /Title (").getBytes(StandardCharsets.ISO_8859_1));
        agregar(pdf, escapar(titulo));
        agregar(pdf, ") /Producer (Guaria Mercado Artesanal) >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));

        int inicioXref = pdf.size();
        StringBuilder xref = new StringBuilder("xref\n0 " + (posiciones.size() + 1) + "\n0000000000 65535 f \n");
        for (int posicion : posiciones) {
            xref.append(String.format("%010d 00000 n \n", posicion));
        }
        xref.append("trailer\n<< /Size ").append(posiciones.size() + 1)
                .append(" /Root 1 0 R /Info ").append(info).append(" 0 R >>\nstartxref\n")
                .append(inicioXref).append("\n%%EOF\n");
        agregar(pdf, xref.toString().getBytes(StandardCharsets.ISO_8859_1));
        return pdf.toByteArray();
    }

    // ------------------------------------------------------------ apoyo
    private void objeto(ByteArrayOutputStream pdf, List<Integer> posiciones, String cuerpo) {
        posiciones.add(pdf.size());
        int numero = posiciones.size();
        agregar(pdf, (numero + " 0 obj\n" + cuerpo + "\nendobj\n").getBytes(StandardCharsets.ISO_8859_1));
    }

    private static void agregar(ByteArrayOutputStream destino, byte[] bytes) {
        destino.write(bytes, 0, bytes.length);
    }

    private void escribir(String operadores) {
        agregar(actual, operadores.getBytes(StandardCharsets.ISO_8859_1));
    }

    private void escribirBytes(byte[] bytes) {
        agregar(actual, bytes);
    }

    /* Texto en WinAnsi con los paréntesis y la barra invertida escapados */
    private static byte[] escapar(String texto) {
        String limpio = texto.replace("₡", "CRC ").replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
        return limpio.getBytes(WIN_ANSI);
    }

    private static String sinTildes(String texto) {
        return java.text.Normalizer.normalize(texto.replace("₡", "CRC "), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }
}
