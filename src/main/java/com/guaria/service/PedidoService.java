package com.guaria.service;

import com.guaria.domain.Cantones;
import com.guaria.domain.CarritoItem;
import com.guaria.domain.EstadoPedido;
import com.guaria.domain.Pedido;
import com.guaria.domain.PedidoLinea;
import com.guaria.domain.Producto;
import com.guaria.domain.Provincias;
import com.guaria.domain.Usuario;
import com.guaria.dto.ComprobanteForm;
import com.guaria.dto.CotizacionEnvio;
import com.guaria.dto.PagoForm;
import com.guaria.dto.Regalo;
import com.guaria.dto.ResultadoPago;
import com.guaria.dto.ResumenCarrito;
import com.guaria.dto.ResumenPedido;
import com.guaria.repository.CarritoItemRepository;
import com.guaria.repository.PedidoRepository;
import com.guaria.repository.ProductoRepository;
import com.guaria.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.Errors;

/**
 * Proceso de compra y gestión de pedidos (HU-09 a HU-12, HU-15 a HU-17).
 *
 * El stock se descuenta en el mismo momento en que el pago queda asegurado:
 * cuando el banco aprueba la tarjeta, o cuando el cliente registra el
 * comprobante SINPE (los productos quedan apartados 24 horas). Si el pago
 * SINPE se rechaza o vence, las unidades vuelven al inventario.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class PedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);
    private static final Locale ES_CR = Locale.forLanguageTag("es-CR");
    /* Guía de Correos de Costa Rica (estándar S10 de la UPU): 2 letras, 8 dígitos, dígito verificador y CR */
    private static final String GUIA = "^[A-Z]{2}\\d{9}CR$";
    private static final int[] PESOS_S10 = {8, 6, 4, 2, 3, 5, 9, 7};

    @PersistenceContext
    private EntityManager entityManager;

    private final PedidoRepository pedidoRepository;
    private final CarritoService carritoService;
    private final CarritoItemRepository carritoItemRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConstanteService constanteService;
    private final EnvioService envioService;
    private final PasarelaPagoService pasarela;
    private final ComprobanteService comprobanteService;
    private final CorreoService correoService;
    private final FavoritoService favoritoService;
    private final Formato formato;

    /* Para los enlaces de los correos que salen de la tarea programada */
    @Value("${guaria.url-base:http://localhost}")
    private String urlBasePorDefecto;

    public PedidoService(PedidoRepository pedidoRepository, CarritoService carritoService,
            CarritoItemRepository carritoItemRepository, ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository, ConstanteService constanteService, EnvioService envioService,
            PasarelaPagoService pasarela, ComprobanteService comprobanteService, CorreoService correoService,
            FavoritoService favoritoService, Formato formato) {
        this.pedidoRepository = pedidoRepository;
        this.carritoService = carritoService;
        this.carritoItemRepository = carritoItemRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.constanteService = constanteService;
        this.envioService = envioService;
        this.pasarela = pasarela;
        this.comprobanteService = comprobanteService;
        this.correoService = correoService;
        this.favoritoService = favoritoService;
        this.formato = formato;
    }

    // ------------------------------------------------------------ resumen de "Entrega y pago"
    /*
     * Productos + empaque para regalo + envío = total, con el IVA incluido
     * (HU-09, HU-15). El IVA es total - total / 1,13.
     */
    @Transactional(readOnly = true)
    public ResumenPedido resumir(Integer idUsuario, Regalo regalo, Pedido.MetodoEntrega metodo,
            String provincia, String canton) {
        ResumenCarrito carrito = carritoService.getResumen(idUsuario);
        List<CarritoItem> disponibles = carrito.getItems().stream().filter(CarritoItem::isDisponible).toList();
        BigDecimal productos = carrito.getTotal();
        BigDecimal costoRegalo = regalo != null && regalo.isActivo()
                ? constanteService.getDecimal(ConstanteService.REGALO_COSTO, new BigDecimal("1500"))
                : BigDecimal.ZERO;
        CotizacionEnvio envio = envioService.cotizar(metodo, provincia, canton, productos);
        BigDecimal total = productos.add(costoRegalo).add(envio.getCosto());
        int porcentaje = constanteService.getEntero(ConstanteService.IVA, 13);
        return new ResumenPedido(disponibles, carrito.getUnidades(), productos, costoRegalo, envio, total,
                iva(total, porcentaje), porcentaje);
    }

    private static BigDecimal iva(BigDecimal total, int porcentaje) {
        BigDecimal divisor = BigDecimal.ONE.add(BigDecimal.valueOf(porcentaje).movePointLeft(2));
        return total.subtract(total.divide(divisor, 2, RoundingMode.HALF_UP));
    }

    // ------------------------------------------------------------ validaciones que dependen de una opción
    public void validar(PagoForm form, Errors errores) {
        if (form.isEnvio()) {
            if (!Provincias.esValida(form.getProvincia())) {
                errores.rejectValue("provincia", "pago.error.provincia");
            } else if (!Cantones.existe(form.getProvincia(), form.getCanton())) {
                errores.rejectValue("canton", "pago.error.canton");
            }
            if (vacio(form.getDistrito())) {
                errores.rejectValue("distrito", "pago.error.distrito");
            }
            if (vacio(form.getOtrasSenas())) {
                errores.rejectValue("otrasSenas", "pago.error.senas");
            }
        }
        if (form.isTarjeta()) {
            String numero = PasarelaPagoService.limpiar(form.getNumeroTarjeta());
            if (!PasarelaPagoService.luhnValido(numero)) {
                errores.rejectValue("numeroTarjeta", "pago.error.tarjeta");
            }
            if (vacio(form.getNombreTarjeta())) {
                errores.rejectValue("nombreTarjeta", "pago.error.nombreTarjeta");
            }
            YearMonth vencimiento = PasarelaPagoService.leerVencimiento(form.getVencimiento());
            if (vencimiento == null) {
                errores.rejectValue("vencimiento", "pago.error.vencimiento");
            } else if (vencimiento.isBefore(YearMonth.now())) {
                errores.rejectValue("vencimiento", "pago.error.vencida");
            }
            if (!PasarelaPagoService.codigoValido(numero, form.getCodigoSeguridad())) {
                errores.rejectValue("codigoSeguridad", "pago.error.codigo");
            }
        }
        if (form.isQuiereFactura()) {
            boolean juridica = form.getTipoCedula() == Pedido.TipoCedula.JURIDICA;
            if (!form.getCedulaLimpia().matches(juridica ? "\\d{10}" : "\\d{9}")) {
                errores.rejectValue("cedula", juridica ? "pago.error.cedula.juridica" : "pago.error.cedula.fisica");
            }
            if (vacio(form.getNombreFactura())) {
                errores.rejectValue("nombreFactura", "pago.error.nombreFactura");
            }
        }
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    // ------------------------------------------------------------ crear el pedido (HU-10)
    /*
     * Con tarjeta: se apartan las unidades, se cobra y el pedido queda
     * "Pagado". Si el banco rechaza el cobro se lanza NegocioException y la
     * transacción se revierte: no se crea el pedido y el carrito queda igual.
     * Con SINPE Móvil: el pedido queda "Recibido" con 24 horas para registrar
     * el comprobante de la transferencia.
     */
    @Transactional
    public Pedido crear(Integer idUsuario, PagoForm form, Regalo regalo, String urlBase) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NegocioException("usuario.error.noExiste"));
        ResumenCarrito carrito = carritoService.getResumen(idUsuario);
        if (carrito.isVacio() || carrito.getUnidades() == 0) {
            throw new NegocioException("pago.error.carritoVacio");
        }
        if (carrito.isConAvisos()) {
            throw new NegocioException("pago.error.carritoAvisos");
        }
        ResumenPedido resumen = resumir(idUsuario, regalo, form.getMetodoEntrega(), form.getProvincia(), form.getCanton());

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setMetodoEntrega(form.getMetodoEntrega());
        pedido.setDestinatario(form.getDestinatario().trim());
        pedido.setTelefono(form.getTelefono());
        if (form.isEnvio()) {
            pedido.setProvincia(form.getProvincia());
            pedido.setCanton(form.getCanton());
            pedido.setDistrito(form.getDistrito().trim());
            pedido.setOtrasSenas(form.getOtrasSenas().trim());
        }
        pedido.setEnGam(resumen.getEnvio().isEnGam());
        pedido.setCostoEnvio(resumen.getEnvio().getCosto());
        boolean esRegalo = regalo != null && regalo.isActivo();
        pedido.setRegalo(esRegalo);
        pedido.setMensajeRegalo(esRegalo && !vacio(regalo.getMensaje()) ? regalo.getMensaje().trim() : null);
        pedido.setCostoRegalo(resumen.getCostoRegalo());
        pedido.setTotalProductos(resumen.getTotalProductos());
        pedido.setTotal(resumen.getTotal());
        pedido.setIva(resumen.getIva());
        pedido.setMetodoPago(form.getMetodoPago());
        if (form.isQuiereFactura()) {
            pedido.setTipoCedula(form.getTipoCedula());
            pedido.setCedula(form.getCedulaLimpia());
            pedido.setNombreFactura(form.getNombreFactura().trim());
        }
        for (CarritoItem item : resumen.getItems()) {
            PedidoLinea linea = new PedidoLinea();
            linea.setPedido(pedido);
            linea.setProducto(item.getProducto());
            linea.setNombre(item.getProducto().getNombre());
            linea.setPrecio(item.getProducto().getPrecio());
            linea.setCantidad(item.getCantidad());
            pedido.getLineas().add(linea);
        }
        pedido.agregarHistorial(EstadoPedido.RECIBIDO, null);

        if (form.isTarjeta()) {
            descontarStock(pedido);
            ResultadoPago pago = pasarela.cobrar(form.getNumeroTarjeta(),
                    PasarelaPagoService.leerVencimiento(form.getVencimiento()), pedido.getTotal());
            if (!pago.isAprobado()) {
                throw new NegocioException(pago.getMotivo());
            }
            pedido.setTarjetaMarca(pago.getMarca());
            pedido.setTarjetaUltimos(pago.getUltimos());
            marcarPagado(pedido, "Pago aprobado por el banco (autorización " + pago.getAutorizacion() + ")");
        } else {
            pedido.setApartadoHasta(LocalDateTime.now().plusHours(horasSinpe()));
        }
        pedidoRepository.saveAndFlush(pedido);
        if (pedido.getEstado() == EstadoPedido.PAGADO) {
            comprobanteService.asignarClave(pedido, pedido.getFechaPago());
        }
        carritoItemRepository.deleteAll(carritoItemRepository.findByUsuario_IdUsuarioOrderByIdItemAsc(idUsuario));

        if (pedido.getEstado() == EstadoPedido.PAGADO) {
            enviarConfirmacionPagada(pedido, urlBase);
        } else {
            enviarInstruccionesSinpe(pedido, urlBase, false);
        }
        log.info("Pedido {} creado: {} con {}, total {}", pedido.getCodigo(), pedido.getEstado(),
                pedido.getMetodoPago(), pedido.getTotal());
        return pedido;
    }

    private void marcarPagado(Pedido pedido, String nota) {
        pedido.setEstado(EstadoPedido.PAGADO);
        pedido.setFechaPago(LocalDateTime.now());
        pedido.setApartadoHasta(null);
        pedido.agregarHistorial(EstadoPedido.PAGADO, nota);
    }

    private int horasSinpe() {
        return constanteService.getEntero(ConstanteService.SINPE_HORAS, 24);
    }

    public String getNumeroSinpe() {
        return constanteService.getValor(ConstanteService.SINPE_NUMERO, "8888-0000");
    }

    // ------------------------------------------------------------ inventario (HU-16)
    /*
     * Descuenta las unidades de cada producto. Cada fila se bloquea (SELECT ...
     * FOR UPDATE) para que dos compras al mismo tiempo no vendan la misma
     * unidad.
     */
    private void descontarStock(Pedido pedido) {
        for (PedidoLinea linea : pedido.getLineas()) {
            Producto producto = bloquear(linea.getProducto().getIdProducto());
            int existencias = producto.getExistencias() == null ? 0 : producto.getExistencias();
            if (!producto.isActivo() || existencias < linea.getCantidad()) {
                throw new NegocioException("pago.error.sinStock", producto.getNombre(), Math.max(existencias, 0));
            }
            producto.setExistencias(existencias - linea.getCantidad());
        }
    }

    /* Las unidades vuelven al inventario; si un producto estaba agotado se avisa a quien lo tiene en favoritos (HU-13) */
    private void devolverStock(Pedido pedido, String urlBase) {
        for (PedidoLinea linea : pedido.getLineas()) {
            Producto producto = bloquear(linea.getProducto().getIdProducto());
            boolean estabaAgotado = producto.isAgotado();
            producto.setExistencias((producto.getExistencias() == null ? 0 : producto.getExistencias()) + linea.getCantidad());
            if (estabaAgotado && producto.isActivo()) {
                favoritoService.avisarDisponible(producto, urlBase);
            }
        }
    }

    private Producto bloquear(Integer idProducto) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new NegocioException("producto.error.noExiste"));
        entityManager.refresh(producto, LockModeType.PESSIMISTIC_WRITE);
        return producto;
    }

    // ------------------------------------------------------------ SINPE Móvil (HU-10)
    /* El cliente registra el comprobante: el pedido pasa a "Pago en revisión" y los productos se apartan 24 h */
    @Transactional
    public Pedido registrarComprobante(Integer idUsuario, Integer idPedido, ComprobanteForm form, String urlBase) {
        Pedido pedido = pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(idPedido, idUsuario)
                .orElseThrow(() -> new NegocioException("pedido.error.noExiste"));
        if (!pedido.isEsperaComprobante()) {
            throw new NegocioException("sinpe.error.estado");
        }
        descontarStock(pedido);
        pedido.setSinpeComprobante(form.getNumero().trim());
        pedido.setSinpeMonto(form.getMonto());
        pedido.setMotivoRechazo(null);
        pedido.setApartadoHasta(LocalDateTime.now().plusHours(horasSinpe()));
        pedido.setEstado(EstadoPedido.PAGO_EN_REVISION);
        pedido.agregarHistorial(EstadoPedido.PAGO_EN_REVISION, "Comprobante SINPE " + pedido.getSinpeComprobante());
        avisar(pedido, "Recibimos tu comprobante del pedido " + pedido.getCodigo(),
                "Recibimos el comprobante " + pedido.getSinpeComprobante() + " por "
                + formato.colones(pedido.getSinpeMonto()) + ". Lo verificaremos en las próximas horas.\n\n"
                + "Tus productos quedan apartados hasta el " + formato.fechaHora(pedido.getApartadoHasta())
                + " mientras tanto.",
                urlBase);
        return pedido;
    }

    /* La tienda confirma que el comprobante coincide con el monto (HU-17) */
    @Transactional
    public Pedido confirmarPago(Integer idPedido, String urlBase) {
        Pedido pedido = getPedidoAdmin(idPedido).orElseThrow(() -> new NegocioException("pedido.error.noExiste"));
        if (pedido.getEstado() != EstadoPedido.PAGO_EN_REVISION) {
            throw new NegocioException("admin.pedido.error.estado");
        }
        if (!pedido.isMontosCoinciden()) {
            throw new NegocioException("admin.pedido.error.montos");
        }
        marcarPagado(pedido, "Pago SINPE verificado");
        comprobanteService.asignarClave(pedido, pedido.getFechaPago());
        enviarConfirmacionPagada(pedido, urlBase);
        return pedido;
    }

    /* El comprobante no coincide: hay que escribir el motivo y el cliente recibe instrucciones (HU-17) */
    @Transactional
    public Pedido rechazarPago(Integer idPedido, String motivo, String urlBase) {
        if (vacio(motivo)) {
            throw new NegocioException("admin.pedido.error.motivo");
        }
        String limpio = motivo.trim();
        if (limpio.length() > 255) {
            limpio = limpio.substring(0, 255);
        }
        Pedido pedido = getPedidoAdmin(idPedido).orElseThrow(() -> new NegocioException("pedido.error.noExiste"));
        if (pedido.getEstado() != EstadoPedido.PAGO_EN_REVISION) {
            throw new NegocioException("admin.pedido.error.estado");
        }
        devolverStock(pedido, urlBase);
        pedido.setEstado(EstadoPedido.RECIBIDO);
        pedido.setMotivoRechazo(limpio);
        pedido.setApartadoHasta(LocalDateTime.now().plusHours(horasSinpe()));
        pedido.agregarHistorial(EstadoPedido.RECIBIDO, "Pago rechazado: " + limpio);
        enviarInstruccionesSinpe(pedido, urlBase, true);
        return pedido;
    }

    /*
     * Un pago SINPE que no se verifica en 24 horas se cancela y los productos
     * vuelven al inventario (HU-17). La llama la tarea programada cada 10
     * minutos y también el panel de pedidos al abrirse.
     */
    @Transactional
    public int cancelarVencidos() {
        LocalDateTime ahora = LocalDateTime.now();
        List<Pedido> vencidos = new ArrayList<>(pedidoRepository.findByEstadoAndApartadoHastaBefore(EstadoPedido.PAGO_EN_REVISION, ahora));
        vencidos.addAll(pedidoRepository.findByEstadoAndApartadoHastaBefore(EstadoPedido.RECIBIDO, ahora));
        for (Pedido pedido : vencidos) {
            if (pedido.getEstado() == EstadoPedido.PAGO_EN_REVISION) {
                devolverStock(pedido, urlBasePorDefecto);
            }
            pedido.setEstado(EstadoPedido.CANCELADO);
            pedido.setApartadoHasta(null);
            pedido.agregarHistorial(EstadoPedido.CANCELADO, "Pago SINPE no verificado en " + horasSinpe() + " horas");
            avisar(pedido, "Cancelamos tu pedido " + pedido.getCodigo(),
                    "No pudimos verificar el pago por SINPE Móvil en " + horasSinpe() + " horas, así que el pedido "
                    + "se canceló y los productos volvieron a la tienda. Si ya hiciste la transferencia, responde a "
                    + "este correo con el comprobante y te ayudamos.", urlBasePorDefecto);
            log.info("Pedido {} cancelado: pago SINPE vencido", pedido.getCodigo());
        }
        return vencidos.size();
    }

    // ------------------------------------------------------------ preparación, envío y entrega (HU-12, HU-17)
    @Transactional
    public Pedido preparar(Integer idPedido, String urlBase) {
        Pedido pedido = getPedidoAdmin(idPedido).orElseThrow(() -> new NegocioException("pedido.error.noExiste"));
        if (pedido.getEstado() != EstadoPedido.PAGADO) {
            throw new NegocioException("admin.pedido.error.estado");
        }
        pedido.setEstado(EstadoPedido.EN_PREPARACION);
        pedido.agregarHistorial(EstadoPedido.EN_PREPARACION, null);
        avisar(pedido, "Estamos preparando tu pedido " + pedido.getCodigo(),
                pedido.isEnvio()
                ? "Ya estamos empacando tus productos. Te escribimos de nuevo cuando salgan por Correos de Costa Rica."
                : "Ya estamos empacando tus productos. Te escribimos cuando estén listos para retirar en Sarchí.",
                urlBase);
        return pedido;
    }

    /* Revisa el formato y el dígito verificador del número de guía (UPU S10) */
    static boolean guiaValida(String numero) {
        if (numero == null || !numero.matches(GUIA)) {
            return false;
        }
        int suma = 0;
        for (int i = 0; i < PESOS_S10.length; i++) {
            suma += PESOS_S10[i] * (numero.charAt(2 + i) - '0');
        }
        int digito = 11 - suma % 11;
        if (digito == 10) {
            digito = 0;
        } else if (digito == 11) {
            digito = 5;
        }
        return digito == numero.charAt(10) - '0';
    }

    /* Para marcar un envío como "Enviado" se exige el número de guía de Correos de Costa Rica */
    @Transactional
    public Pedido enviar(Integer idPedido, String guia, String urlBase) {
        Pedido pedido = getPedidoAdmin(idPedido).orElseThrow(() -> new NegocioException("pedido.error.noExiste"));
        if (pedido.getEstado() != EstadoPedido.EN_PREPARACION || !pedido.isEnvio()) {
            throw new NegocioException("admin.pedido.error.estado");
        }
        String numero = guia == null ? "" : guia.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        if (!guiaValida(numero)) {
            throw new NegocioException("admin.pedido.error.guia");
        }
        pedido.setNumeroGuia(numero);
        pedido.setEstado(EstadoPedido.ENVIADO);
        pedido.agregarHistorial(EstadoPedido.ENVIADO, "Guía de Correos de Costa Rica " + numero);
        avisar(pedido, "Tu pedido " + pedido.getCodigo() + " va en camino",
                "Entregamos tu paquete a Correos de Costa Rica. El número de guía es " + numero
                + ".\nLlega entre el " + formato.dia(pedido.getEntregaDesde()) + " y el "
                + formato.dia(pedido.getEntregaHasta()) + ".", urlBase);
        return pedido;
    }

    @Transactional
    public Pedido entregar(Integer idPedido, String urlBase) {
        Pedido pedido = getPedidoAdmin(idPedido).orElseThrow(() -> new NegocioException("pedido.error.noExiste"));
        boolean puede = pedido.getEstado() == EstadoPedido.ENVIADO
                || (pedido.getEstado() == EstadoPedido.EN_PREPARACION && !pedido.isEnvio());
        if (!puede) {
            throw new NegocioException("admin.pedido.error.estado");
        }
        pedido.setEstado(EstadoPedido.ENTREGADO);
        pedido.agregarHistorial(EstadoPedido.ENTREGADO, pedido.isEnvio() ? null : "Retirado en Sarchí");
        StringBuilder texto = new StringBuilder("¡Tu pedido llegó! Esperamos que lo disfrutes.\n\n"
                + "¿Nos cuentas qué te pareció? Puedes calificar cada producto en su página:\n");
        for (PedidoLinea linea : pedido.getLineas()) {
            texto.append("- ").append(linea.getNombre()).append(": ").append(urlBase)
                    .append("/producto/").append(linea.getProducto().getIdProducto()).append('\n');
        }
        avisar(pedido, "Entregamos tu pedido " + pedido.getCodigo(), texto.toString(), urlBase);
        return pedido;
    }

    // ------------------------------------------------------------ consultas
    @Transactional(readOnly = true)
    public List<Pedido> getMisPedidos(Integer idUsuario) {
        return pedidoRepository.findByUsuario_IdUsuarioOrderByFechaCreacionDescIdPedidoDesc(idUsuario);
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> getPedido(Integer idUsuario, Integer idPedido) {
        return pedidoRepository.findByIdPedidoAndUsuario_IdUsuario(idPedido, idUsuario);
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> getPedidoAdmin(Integer idPedido) {
        return idPedido == null ? Optional.empty() : pedidoRepository.findById(idPedido);
    }

    /* Pedidos del panel; los de "Pago en revisión" van primero (HU-17) */
    @Transactional(readOnly = true)
    public List<Pedido> getPanel(EstadoPedido estado) {
        return pedidoRepository.buscarPanel(estado);
    }

    /* Cantidad de pedidos en cada estado, en el orden del proceso */
    @Transactional(readOnly = true)
    public Map<EstadoPedido, Long> getConteos() {
        Map<EstadoPedido, Long> conteos = new EnumMap<>(EstadoPedido.class);
        for (EstadoPedido e : EstadoPedido.values()) {
            conteos.put(e, 0L);
        }
        for (Object[] fila : pedidoRepository.contarPorEstado()) {
            conteos.put((EstadoPedido) fila[0], (Long) fila[1]);
        }
        return conteos;
    }

    @Transactional(readOnly = true)
    public long contarEnRevision() {
        return pedidoRepository.countByEstado(EstadoPedido.PAGO_EN_REVISION);
    }

    // ------------------------------------------------------------ correos (HU-11, HU-12)
    private void avisar(Pedido pedido, String asunto, String cuerpo, String urlBase) {
        Usuario usuario = pedido.getUsuario();
        String texto = "Hola " + usuario.getPrimerNombre() + ":\n\n" + cuerpo + "\n\n"
                + "Puedes ver el estado de tu pedido en " + urlBase + "/pedido/listado?ver=" + pedido.getIdPedido()
                + "\n\nGuaria Mercado Artesanal";
        correoService.enviar(usuario.getCorreo(), asunto, texto);
    }

    private String resumenTexto(Pedido pedido) {
        StringBuilder sb = new StringBuilder();
        for (PedidoLinea linea : pedido.getLineas()) {
            sb.append("- ").append(linea.getNombre()).append(" × ").append(linea.getCantidad()).append(": ")
                    .append(formato.colones(linea.getSubtotal())).append('\n');
        }
        if (pedido.isRegalo()) {
            sb.append("- Empaque para regalo: ").append(formato.colones(pedido.getCostoRegalo())).append('\n');
        }
        sb.append("- Envío: ").append(pedido.getCostoEnvio().signum() == 0 ? "gratis" : formato.colones(pedido.getCostoEnvio()))
                .append('\n');
        sb.append("Total: ").append(formato.colones(pedido.getTotal())).append(" (incluye IVA de ")
                .append(formato.colones(pedido.getIva())).append(")\n");
        return sb.toString();
    }

    /* Confirmación del pago con la factura o el tiquete electrónico en PDF y XML (HU-11) */
    private void enviarConfirmacionPagada(Pedido pedido, String urlBase) {
        Usuario usuario = pedido.getUsuario();
        LocalDate desde = pedido.getEntregaDesde();
        LocalDate hasta = pedido.getEntregaHasta();
        String entrega = pedido.isEnvio()
                ? "Llega entre el " + formato.dia(desde) + " y el " + formato.dia(hasta) + " a "
                + pedido.getDistrito() + ", " + pedido.getCanton() + "."
                : "Estará listo para retirar en Sarchí Norte el " + formato.dia(desde)
                + " (lunes a sábado, de 9:00 a. m. a 5:00 p. m.).";
        String texto = "Hola " + usuario.getPrimerNombre() + ":\n\n"
                + "¡Gracias por tu compra! El pago del pedido " + pedido.getCodigo() + " quedó confirmado.\n\n"
                + resumenTexto(pedido) + "\n" + entrega + "\n\n"
                + "Adjuntamos tu " + comprobanteService.tituloComprobante(pedido).toLowerCase(ES_CR)
                + " en PDF y XML. Te avisaremos por correo cada vez que tu pedido cambie de estado.\n\n"
                + "Ver tu pedido: " + urlBase + "/pedido/listado?ver=" + pedido.getIdPedido() + "\n\n"
                + "Guaria Mercado Artesanal";
        List<CorreoService.Adjunto> adjuntos = List.of(
                new CorreoService.Adjunto(comprobanteService.nombreArchivo(pedido, "pdf"), "application/pdf",
                        comprobanteService.pdf(pedido)),
                new CorreoService.Adjunto(comprobanteService.nombreArchivo(pedido, "xml"), "application/xml",
                        comprobanteService.xml(pedido)));
        correoService.enviar(usuario.getCorreo(), "Pedido " + pedido.getCodigo() + " confirmado", texto, adjuntos);
    }

    /* Instrucciones para pagar por SINPE Móvil: número, monto exacto y código del pedido (HU-10, HU-17) */
    private void enviarInstruccionesSinpe(Pedido pedido, String urlBase, boolean rechazado) {
        StringBuilder cuerpo = new StringBuilder();
        if (rechazado) {
            cuerpo.append("Revisamos el comprobante de tu transferencia y no pudimos aceptarlo: ")
                    .append(pedido.getMotivoRechazo()).append("\n\n")
                    .append("Tus productos volvieron a la tienda, pero tu pedido sigue abierto. ");
        } else {
            cuerpo.append("Recibimos tu pedido ").append(pedido.getCodigo()).append(".\n\n").append(resumenTexto(pedido))
                    .append('\n');
        }
        cuerpo.append("Para pagar por SINPE Móvil:\n")
                .append("1. Transfiere ").append(formato.colones(pedido.getTotal())).append(" al número ")
                .append(getNumeroSinpe()).append(" (Guaria Mercado Artesanal).\n")
                .append("2. Escribe ").append(pedido.getCodigo()).append(" en el detalle de la transferencia.\n")
                .append("3. Registra el número de comprobante en tu pedido: ").append(urlBase).append("/pedido/")
                .append(pedido.getIdPedido()).append("/sinpe\n\n")
                .append("Tienes hasta el ").append(formato.fechaHora(pedido.getApartadoHasta()))
                .append(" para registrar un comprobante válido; si no, el pedido se cancela.");
        avisar(pedido, rechazado ? "Revisa el pago de tu pedido " + pedido.getCodigo()
                : "Instrucciones para pagar tu pedido " + pedido.getCodigo(), cuerpo.toString(), urlBase);
    }
}
