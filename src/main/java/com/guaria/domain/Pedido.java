package com.guaria.domain;

import com.guaria.dto.PasoPedido;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Pedido de un cliente (HU-09 a HU-12, HU-15, HU-17). Guarda una copia del
 * nombre y del precio de cada producto, así el pedido se conserva aunque el
 * producto cambie de precio o se desactive (HU-16).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "pedido")
public class Pedido implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum MetodoEntrega {
        ENVIO, RETIRO
    }

    public enum MetodoPago {
        TARJETA, SINPE
    }

    public enum TipoCedula {
        FISICA, JURIDICA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Integer idPedido;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPedido estado;

    // ------------------------------------------------------------ entrega (HU-09) y regalo (HU-15)
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_entrega", nullable = false, length = 10)
    private MetodoEntrega metodoEntrega;

    /* Quien recibe el paquete: el cliente o la persona a quien se regala */
    @Column(nullable = false, length = 80)
    private String destinatario;

    @Column(length = 8)
    private String telefono;

    @Column(length = 20)
    private String provincia;

    @Column(length = 50)
    private String canton;

    @Column(length = 50)
    private String distrito;

    @Column(name = "otras_senas", length = 255)
    private String otrasSenas;

    @Column(name = "en_gam")
    private boolean enGam;

    @Column(name = "costo_envio", precision = 12, scale = 2, nullable = false)
    private BigDecimal costoEnvio;

    private boolean regalo;

    @Column(name = "mensaje_regalo", length = 200)
    private String mensajeRegalo;

    @Column(name = "costo_regalo", precision = 12, scale = 2, nullable = false)
    private BigDecimal costoRegalo;

    // ------------------------------------------------------------ montos (con IVA incluido)
    @Column(name = "total_productos", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalProductos;

    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal total;

    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal iva;

    // ------------------------------------------------------------ pago (HU-10, HU-17)
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 10)
    private MetodoPago metodoPago;

    @Column(name = "tarjeta_marca", length = 20)
    private String tarjetaMarca;

    /* Solo los últimos 4 dígitos: el número completo nunca se guarda */
    @Column(name = "tarjeta_ultimos", length = 4)
    private String tarjetaUltimos;

    @Column(name = "sinpe_comprobante", length = 25)
    private String sinpeComprobante;

    @Column(name = "sinpe_monto", precision = 12, scale = 2)
    private BigDecimal sinpeMonto;

    /* Hasta cuándo se apartan los productos mientras se verifica el SINPE (24 h) */
    @Column(name = "apartado_hasta")
    private LocalDateTime apartadoHasta;

    @Column(name = "motivo_rechazo", length = 255)
    private String motivoRechazo;

    @Column(name = "numero_guia", length = 20)
    private String numeroGuia;

    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    // ------------------------------------------------------------ comprobante electrónico (HU-11)
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_cedula", length = 10)
    private TipoCedula tipoCedula;

    @Column(length = 10)
    private String cedula;

    @Column(name = "nombre_factura", length = 100)
    private String nombreFactura;

    @Column(name = "clave_comprobante", length = 50)
    private String claveComprobante;

    @Column(length = 20)
    private String consecutivo;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idLinea ASC")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<PedidoLinea> lineas = new ArrayList<>();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC, idHistorial ASC")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<PedidoHistorial> historial = new ArrayList<>();

    // ------------------------------------------------------------ datos para las vistas
    /* Código que ve el cliente y que va en el detalle del SINPE: GUA-10482 */
    public String getCodigo() {
        return "GUA-" + (idPedido == null ? "" : idPedido);
    }

    public int getUnidades() {
        return lineas == null ? 0 : lineas.stream().mapToInt(PedidoLinea::getCantidad).sum();
    }

    public boolean isEnvio() {
        return metodoEntrega == MetodoEntrega.ENVIO;
    }

    public boolean isSinpe() {
        return metodoPago == MetodoPago.SINPE;
    }

    /* Con cédula es factura electrónica; sin cédula, tiquete electrónico (HU-11) */
    public boolean isFactura() {
        return cedula != null && !cedula.isBlank();
    }

    /* 112340567 -> 1-1234-0567; 3101123456 -> 3-101-123456 */
    public String getCedulaFormateada() {
        if (!isFactura()) {
            return "";
        }
        if (cedula.length() == 9) {
            return cedula.charAt(0) + "-" + cedula.substring(1, 5) + "-" + cedula.substring(5);
        }
        if (cedula.length() == 10) {
            return cedula.charAt(0) + "-" + cedula.substring(1, 4) + "-" + cedula.substring(4);
        }
        return cedula;
    }

    /* "cédula física 1-1234-0567" */
    public String getCedulaTexto() {
        if (!isFactura()) {
            return "";
        }
        return (tipoCedula == TipoCedula.JURIDICA ? "cédula jurídica " : "cédula física ") + getCedulaFormateada();
    }

    /* El cliente todavía puede registrar (o corregir) el comprobante SINPE */
    public boolean isEsperaComprobante() {
        return isSinpe() && estado == EstadoPedido.RECIBIDO;
    }

    public boolean isMontosCoinciden() {
        return sinpeMonto != null && total != null && sinpeMonto.compareTo(total) == 0;
    }

    /* Horas que faltan para que venza el apartado del SINPE (0 si ya venció) */
    public long getHorasParaVencer() {
        if (apartadoHasta == null) {
            return 0;
        }
        long minutos = Duration.between(LocalDateTime.now(), apartadoHasta).toMinutes();
        return minutos <= 0 ? 0 : (minutos + 59) / 60;
    }

    public LocalDateTime getFechaDe(EstadoPedido buscado) {
        if (historial == null) {
            return null;
        }
        return historial.stream()
                .filter(h -> h.getEstado() == buscado)
                .map(PedidoHistorial::getFecha)
                .findFirst()
                .orElse(null);
    }

    /* Cuándo se entregó o se retiró el pedido */
    public LocalDateTime getFechaEntrega() {
        return getFechaDe(EstadoPedido.ENTREGADO);
    }

    /* Fecha estimada de entrega o de retiro: 2–3 días hábiles en la GAM, 3–5 fuera, 1 para retiro */
    public LocalDate getEntregaDesde() {
        return sumarDiasHabiles(fechaBase(), isEnvio() ? (enGam ? 2 : 3) : 1);
    }

    public LocalDate getEntregaHasta() {
        return sumarDiasHabiles(fechaBase(), isEnvio() ? (enGam ? 3 : 5) : 1);
    }

    private LocalDate fechaBase() {
        LocalDateTime base = fechaPago != null ? fechaPago : fechaCreacion;
        return (base != null ? base : LocalDateTime.now()).toLocalDate();
    }

    static LocalDate sumarDiasHabiles(LocalDate desde, int dias) {
        LocalDate fecha = desde;
        int sumados = 0;
        while (sumados < dias) {
            fecha = fecha.plusDays(1);
            if (fecha.getDayOfWeek() != DayOfWeek.SATURDAY && fecha.getDayOfWeek() != DayOfWeek.SUNDAY) {
                sumados++;
            }
        }
        return fecha;
    }

    /*
     * Pasos de la línea de tiempo (HU-12): Recibido, Pagado, En preparación,
     * Enviado y Entregado. Un retiro en Sarchí no tiene el paso "Enviado".
     */
    public List<PasoPedido> getPasos() {
        List<EstadoPedido> pasos = isEnvio()
                ? List.of(EstadoPedido.RECIBIDO, EstadoPedido.PAGADO, EstadoPedido.EN_PREPARACION,
                        EstadoPedido.ENVIADO, EstadoPedido.ENTREGADO)
                : List.of(EstadoPedido.RECIBIDO, EstadoPedido.PAGADO, EstadoPedido.EN_PREPARACION,
                        EstadoPedido.ENTREGADO);
        int alcanzado = switch (estado) {
            case RECIBIDO, PAGO_EN_REVISION, CANCELADO -> 0;
            case PAGADO -> 1;
            case EN_PREPARACION -> 2;
            case ENVIADO -> 3;
            case ENTREGADO -> pasos.size() - 1;
        };
        List<PasoPedido> lista = new ArrayList<>();
        for (int i = 0; i < pasos.size(); i++) {
            EstadoPedido paso = pasos.get(i);
            // Un pedido entregado ya terminó: todos los pasos quedan marcados como hechos
            lista.add(new PasoPedido(paso, getFechaDe(paso), i <= alcanzado,
                    i == alcanzado && estado != EstadoPedido.ENTREGADO));
        }
        return lista;
    }

    public void agregarHistorial(EstadoPedido nuevo, String nota) {
        PedidoHistorial h = new PedidoHistorial();
        h.setPedido(this);
        h.setEstado(nuevo);
        h.setNota(nota);
        h.setFecha(LocalDateTime.now());
        historial.add(h);
    }
}
