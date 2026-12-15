package com.guaria.service;

import com.guaria.domain.Pedido;
import com.guaria.domain.PedidoLinea;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Comprobante electrónico de un pedido pagado (HU-11): factura electrónica si
 * el cliente dio su cédula física (9 dígitos) o jurídica (10 dígitos), o
 * tiquete electrónico si no la dio. Genera la clave numérica de 50 dígitos, el
 * XML con la estructura de los comprobantes del Ministerio de Hacienda
 * (versión 4.4, simplificada) y su representación en PDF.
 *
 * Es una simulación académica: el XML no se firma ni se envía a Hacienda.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class ComprobanteService {

    public static final String EMISOR = "Guaria Mercado Artesanal";
    private static final String UBICACION = "Sarchí Norte, Sarchí, Alajuela, Costa Rica";
    private static final String NS = "https://cdn.comprobanteselectronicos.go.cr/xml-schemas/v4.4/";
    private static final ZoneId COSTA_RICA = ZoneId.of("America/Costa_Rica");
    private static final BigDecimal DIVISOR_IVA = new BigDecimal("1.13");

    private final ConstanteService constanteService;
    private final Formato formato;

    public ComprobanteService(ConstanteService constanteService, Formato formato) {
        this.constanteService = constanteService;
        this.formato = formato;
    }

    private String cedulaEmisor() {
        return constanteService.getValor(ConstanteService.EMISOR_CEDULA, "3101000000");
    }

    /*
     * Consecutivo de 20 dígitos (sucursal 001, terminal 00001, tipo 01 factura
     * o 04 tiquete y un número de 10 dígitos) y clave de 50 dígitos: 506 +
     * fecha DDMMAA + cédula del emisor (12) + consecutivo (20) + situación 1 +
     * código de seguridad (8).
     */
    public void asignarClave(Pedido pedido, LocalDateTime fecha) {
        String tipo = pedido.isFactura() ? "01" : "04";
        String consecutivo = "001" + "00001" + tipo + String.format("%010d", pedido.getIdPedido());
        String seguridad = String.format("%08d", Math.floorMod(pedido.getIdPedido() * 7919L + 13, 100_000_000L));
        String emisor = String.format("%012d", Long.parseLong(cedulaEmisor()));
        String clave = "506" + fecha.format(DateTimeFormatter.ofPattern("ddMMyy")) + emisor + consecutivo + "1" + seguridad;
        pedido.setConsecutivo(consecutivo);
        pedido.setClaveComprobante(clave);
    }

    public String nombreArchivo(Pedido pedido, String extension) {
        return (pedido.isFactura() ? "factura-" : "tiquete-") + pedido.getCodigo() + "." + extension;
    }

    public String tituloComprobante(Pedido pedido) {
        return pedido.isFactura() ? "Factura electrónica" : "Tiquete electrónico";
    }

    // ------------------------------------------------------------ líneas del comprobante
    /* Productos, más el envío y el empaque para regalo si los hay; todos con IVA incluido */
    private List<Object[]> lineas(Pedido pedido) {
        List<Object[]> lista = new ArrayList<>();
        for (PedidoLinea l : pedido.getLineas()) {
            lista.add(new Object[]{l.getCantidad(), l.getNombre(), l.getPrecio()});
        }
        if (pedido.getCostoEnvio() != null && pedido.getCostoEnvio().signum() > 0) {
            lista.add(new Object[]{1, "Envío por Correos de Costa Rica", pedido.getCostoEnvio()});
        }
        if (pedido.getCostoRegalo() != null && pedido.getCostoRegalo().signum() > 0) {
            lista.add(new Object[]{1, "Empaque para regalo", pedido.getCostoRegalo()});
        }
        return lista;
    }

    // ------------------------------------------------------------ XML
    public byte[] xml(Pedido pedido) {
        try {
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setNamespaceAware(true);
            Document doc = fabrica.newDocumentBuilder().newDocument();
            String raiz = pedido.isFactura() ? "FacturaElectronica" : "TiqueteElectronico";
            String ns = NS + (pedido.isFactura() ? "facturaElectronica" : "tiqueteElectronico");
            doc.appendChild(doc.createComment(" Comprobante generado por el proyecto académico Guaria Mercado Artesanal."
                    + " Estructura simplificada basada en los Anexos y Estructuras v4.4 del Ministerio de Hacienda;"
                    + " no fue firmado ni enviado a Hacienda. "));
            Element comprobante = doc.createElementNS(ns, raiz);
            doc.appendChild(comprobante);

            hijo(doc, comprobante, ns, "Clave", pedido.getClaveComprobante());
            hijo(doc, comprobante, ns, "ProveedorSistemas", cedulaEmisor());
            hijo(doc, comprobante, ns, "NumeroConsecutivo", pedido.getConsecutivo());
            LocalDateTime emision = pedido.getFechaPago() != null ? pedido.getFechaPago() : LocalDateTime.now();
            hijo(doc, comprobante, ns, "FechaEmision", emision.atZone(COSTA_RICA).toOffsetDateTime()
                    .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));

            Element emisor = hijo(doc, comprobante, ns, "Emisor", null);
            hijo(doc, emisor, ns, "Nombre", EMISOR);
            Element idEmisor = hijo(doc, emisor, ns, "Identificacion", null);
            hijo(doc, idEmisor, ns, "Tipo", "02");
            hijo(doc, idEmisor, ns, "Numero", cedulaEmisor());
            hijo(doc, emisor, ns, "OtrasSenas", UBICACION);

            if (pedido.isFactura()) {
                Element receptor = hijo(doc, comprobante, ns, "Receptor", null);
                hijo(doc, receptor, ns, "Nombre", pedido.getNombreFactura());
                Element idReceptor = hijo(doc, receptor, ns, "Identificacion", null);
                hijo(doc, idReceptor, ns, "Tipo", pedido.getTipoCedula() == Pedido.TipoCedula.JURIDICA ? "02" : "01");
                hijo(doc, idReceptor, ns, "Numero", pedido.getCedula());
                hijo(doc, receptor, ns, "CorreoElectronico", pedido.getUsuario().getCorreo());
            }
            hijo(doc, comprobante, ns, "CondicionVenta", "01");

            Element detalle = hijo(doc, comprobante, ns, "DetalleServicio", null);
            BigDecimal totalVenta = BigDecimal.ZERO;
            BigDecimal totalImpuesto = BigDecimal.ZERO;
            int numero = 1;
            for (Object[] l : lineas(pedido)) {
                int cantidad = (Integer) l[0];
                BigDecimal precioConIva = (BigDecimal) l[2];
                BigDecimal totalLinea = precioConIva.multiply(BigDecimal.valueOf(cantidad));
                BigDecimal base = totalLinea.divide(DIVISOR_IVA, 5, RoundingMode.HALF_UP);
                BigDecimal impuesto = totalLinea.subtract(base);
                BigDecimal unitario = precioConIva.divide(DIVISOR_IVA, 5, RoundingMode.HALF_UP);
                Element linea = hijo(doc, detalle, ns, "LineaDetalle", null);
                hijo(doc, linea, ns, "NumeroLinea", String.valueOf(numero++));
                hijo(doc, linea, ns, "Cantidad", cantidad + ".000");
                hijo(doc, linea, ns, "UnidadMedida", "Unid");
                hijo(doc, linea, ns, "Detalle", (String) l[1]);
                hijo(doc, linea, ns, "PrecioUnitario", unitario.toPlainString());
                hijo(doc, linea, ns, "MontoTotal", base.toPlainString());
                hijo(doc, linea, ns, "SubTotal", base.toPlainString());
                hijo(doc, linea, ns, "BaseImponible", base.toPlainString());
                Element iva = hijo(doc, linea, ns, "Impuesto", null);
                hijo(doc, iva, ns, "Codigo", "01");
                hijo(doc, iva, ns, "CodigoTarifaIVA", "08");
                hijo(doc, iva, ns, "Tarifa", "13.00");
                hijo(doc, iva, ns, "Monto", impuesto.toPlainString());
                hijo(doc, linea, ns, "ImpuestoNeto", impuesto.toPlainString());
                hijo(doc, linea, ns, "MontoTotalLinea", totalLinea.setScale(5, RoundingMode.HALF_UP).toPlainString());
                totalVenta = totalVenta.add(base);
                totalImpuesto = totalImpuesto.add(impuesto);
            }

            Element resumen = hijo(doc, comprobante, ns, "ResumenFactura", null);
            Element moneda = hijo(doc, resumen, ns, "CodigoTipoMoneda", null);
            hijo(doc, moneda, ns, "CodigoMoneda", "CRC");
            hijo(doc, moneda, ns, "TipoCambio", "1.00000");
            hijo(doc, resumen, ns, "TotalMercanciasGravadas", totalVenta.toPlainString());
            hijo(doc, resumen, ns, "TotalGravado", totalVenta.toPlainString());
            hijo(doc, resumen, ns, "TotalVenta", totalVenta.toPlainString());
            hijo(doc, resumen, ns, "TotalVentaNeta", totalVenta.toPlainString());
            hijo(doc, resumen, ns, "TotalImpuesto", totalImpuesto.toPlainString());
            Element medio = hijo(doc, resumen, ns, "MedioPago", null);
            // 02 tarjeta, 06 SINPE Móvil
            hijo(doc, medio, ns, "TipoMedioPago", pedido.isSinpe() ? "06" : "02");
            hijo(doc, medio, ns, "TotalMedioPago", pedido.getTotal().setScale(5, RoundingMode.HALF_UP).toPlainString());
            hijo(doc, resumen, ns, "TotalComprobante", pedido.getTotal().setScale(5, RoundingMode.HALF_UP).toPlainString());

            Transformer t = TransformerFactory.newInstance().newTransformer();
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            t.setOutputProperty(OutputKeys.INDENT, "yes");
            t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            t.transform(new DOMSource(doc), new StreamResult(salida));
            return salida.toByteArray();
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IllegalStateException("No se pudo generar el XML del comprobante", e);
        }
    }

    private static Element hijo(Document doc, Element padre, String ns, String nombre, String texto) {
        Element e = doc.createElementNS(ns, nombre);
        if (texto != null) {
            e.setTextContent(texto);
        }
        padre.appendChild(e);
        return e;
    }

    // ------------------------------------------------------------ PDF
    public byte[] pdf(Pedido pedido) {
        String titulo = tituloComprobante(pedido) + " " + pedido.getCodigo();
        PdfSimple pdf = new PdfSimple(titulo);
        float izq = 50;
        float der = 562;

        // Encabezado morado con el nombre de la tienda
        pdf.rectangulo(0, 0, PdfSimple.ANCHO, 92, 107, 42, 107);
        pdf.texto(izq, 46, "Guaria", true, 24, 255, 255, 255);
        pdf.texto(izq, 64, "Mercado Artesanal", false, 10, 241, 230, 241);
        String tipo = tituloComprobante(pedido).toUpperCase();
        pdf.texto(der - pdf.ancho(tipo, 13), 40, tipo, true, 13, 255, 255, 255);
        String consecutivo = "N.º " + pedido.getConsecutivo();
        pdf.texto(der - pdf.ancho(consecutivo, 9), 57, consecutivo, false, 9, 241, 230, 241);
        String codigo = "Pedido " + pedido.getCodigo();
        pdf.texto(der - pdf.ancho(codigo, 9), 71, codigo, false, 9, 241, 230, 241);

        float y = 118;
        pdf.texto(izq, y, "CLAVE NUMÉRICA", true, 7.5f, 92, 84, 93);
        pdf.texto(izq, y + 13, pedido.getClaveComprobante(), false, 9.5f);

        // Emisor y receptor
        y = 160;
        pdf.texto(izq, y, "EMISOR", true, 7.5f, 92, 84, 93);
        pdf.texto(izq, y + 15, EMISOR, true, 10);
        pdf.texto(izq, y + 29, "Cédula jurídica " + formatoJuridica(cedulaEmisor()), false, 9);
        pdf.texto(izq, y + 42, UBICACION, false, 9);

        float x2 = 330;
        pdf.texto(x2, y, "RECEPTOR", true, 7.5f, 92, 84, 93);
        if (pedido.isFactura()) {
            pdf.texto(x2, y + 15, pedido.getNombreFactura(), true, 10);
            String tipoCedula = pedido.getTipoCedula() == Pedido.TipoCedula.JURIDICA ? "Cédula jurídica " : "Cédula física ";
            pdf.texto(x2, y + 29, tipoCedula + pedido.getCedulaFormateada(), false, 9);
        } else {
            pdf.texto(x2, y + 15, pedido.getUsuario().getNombre(), true, 10);
            pdf.texto(x2, y + 29, "Consumidor final", false, 9);
        }
        pdf.texto(x2, y + 42, pedido.getUsuario().getCorreo(), false, 9);

        // Datos de la venta
        y = 230;
        pdf.linea(izq, y - 12, der, y - 12, 0.6f, 228);
        LocalDateTime emision = pedido.getFechaPago() != null ? pedido.getFechaPago() : LocalDateTime.now();
        pdf.texto(izq, y + 2, "Fecha de emisión: " + emision.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), false, 9);
        pdf.texto(x2, y + 2, "Condición de venta: contado", false, 9);
        String medio = pedido.isSinpe()
                ? "Medio de pago: SINPE Móvil"
                : "Medio de pago: " + pedido.getTarjetaMarca() + " terminada en " + pedido.getTarjetaUltimos();
        pdf.texto(izq, y + 16, medio, false, 9);
        if (pedido.isRegalo()) {
            pdf.texto(x2, y + 16, "Pedido para regalo", false, 9);
        }

        // Tabla de líneas
        y = 266;
        pdf.rectangulo(izq, y, der - izq, 22, 246, 242, 246);
        pdf.texto(izq + 8, y + 15, "Cant.", true, 8.5f);
        pdf.texto(izq + 48, y + 15, "Descripción", true, 8.5f);
        pdf.textoDerecha(der - 110, y + 15, "Precio unitario", true, 8.5f);
        pdf.textoDerecha(der - 8, y + 15, "Monto", true, 8.5f);
        y += 22;
        for (Object[] l : lineas(pedido)) {
            int cantidad = (Integer) l[0];
            BigDecimal precio = (BigDecimal) l[2];
            List<String> descripcion = pdf.partir((String) l[1], 260, 9.5f);
            float alto = 10 + descripcion.size() * 13;
            if (y + alto > 690) {
                pdf.nuevaPagina();
                y = 60;
            }
            pdf.texto(izq + 8, y + 16, String.valueOf(cantidad), false, 9.5f);
            for (int i = 0; i < descripcion.size(); i++) {
                pdf.texto(izq + 48, y + 16 + i * 13, descripcion.get(i), false, 9.5f);
            }
            pdf.textoDerecha(der - 110, y + 16, colones(precio), false, 9.5f);
            pdf.textoDerecha(der - 8, y + 16, colones(precio.multiply(BigDecimal.valueOf(cantidad))), false, 9.5f);
            y += alto;
            pdf.linea(izq, y, der, y, 0.5f, 228);
        }

        // Totales: los precios ya incluyen el IVA del 13 %
        if (y > 640) {
            pdf.nuevaPagina();
            y = 60;
        }
        BigDecimal sinIva = pedido.getTotal().subtract(pedido.getIva());
        y += 22;
        pdf.texto(der - 230, y, "Subtotal sin IVA", false, 9.5f);
        pdf.textoDerecha(der - 8, y, colones(sinIva), false, 9.5f);
        y += 16;
        pdf.texto(der - 230, y, "IVA (13 %)", false, 9.5f);
        pdf.textoDerecha(der - 8, y, colones(pedido.getIva()), false, 9.5f);
        y += 10;
        pdf.linea(der - 230, y, der, y, 0.8f, 143);
        y += 18;
        pdf.texto(der - 230, y, "Total", true, 12);
        pdf.textoDerecha(der - 8, y, colones(pedido.getTotal()), true, 12);

        // Nota de la simulación
        float yNota = 735;
        pdf.linea(izq, yNota - 16, der, yNota - 16, 0.5f, 228);
        String nota = "Representación gráfica de un comprobante generado por el proyecto académico Guaria Mercado "
                + "Artesanal (Universidad Fidélitas). No fue firmado ni enviado al Ministerio de Hacienda y no tiene "
                + "validez tributaria. Montos en colones costarricenses (CRC) con IVA incluido.";
        List<String> lineasNota = pdf.partir(nota, der - izq, 8);
        for (int i = 0; i < lineasNota.size(); i++) {
            pdf.texto(izq, yNota + i * 11, lineasNota.get(i), false, 8, 92, 84, 93);
        }
        return pdf.generar();
    }

    /* "₡12 000" -> en el PDF se escribe "CRC 12 000" (WinAnsi no tiene el símbolo del colón) */
    private String colones(BigDecimal monto) {
        return formato.colones(monto).replace(' ', ' ');
    }

    private static String formatoJuridica(String cedula) {
        return cedula.length() == 10 ? cedula.charAt(0) + "-" + cedula.substring(1, 4) + "-" + cedula.substring(4) : cedula;
    }
}
