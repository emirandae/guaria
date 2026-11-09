package com.guaria.service;

import com.guaria.domain.CarritoItem;
import com.guaria.domain.Producto;
import com.guaria.domain.Usuario;
import com.guaria.dto.ResultadoCarrito;
import com.guaria.dto.ResumenCarrito;
import com.guaria.repository.CarritoItemRepository;
import com.guaria.repository.ProductoRepository;
import com.guaria.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carrito guardado en la base de datos para cada cliente (HU-07, HU-08). Como
 * vive en la base, se conserva al cerrar el navegador y al volver a ingresar.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class CarritoService {

    private final CarritoItemRepository carritoItemRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConstanteService constanteService;

    public CarritoService(CarritoItemRepository carritoItemRepository, ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository, ConstanteService constanteService) {
        this.carritoItemRepository = carritoItemRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.constanteService = constanteService;
    }

    /* Unidades en el carrito, para el contador del encabezado */
    @Transactional(readOnly = true)
    public int contarUnidades(Integer idUsuario) {
        Long unidades = carritoItemRepository.contarUnidades(idUsuario);
        return unidades == null ? 0 : unidades.intValue();
    }

    /*
     * Agrega unidades de un producto. Si se pide más de lo que hay, la
     * cantidad se limita al stock y se avisa (HU-08).
     */
    @Transactional
    public ResultadoCarrito agregar(Integer idUsuario, Integer idProducto, int cantidad) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException("producto.error.noExiste"));
        if (!producto.isActivo()) {
            return new ResultadoCarrito(ResultadoCarrito.Estado.NO_DISPONIBLE, producto.getNombre(), 0, 0);
        }
        int disponibles = producto.getExistencias() == null ? 0 : producto.getExistencias();
        if (disponibles <= 0) {
            return new ResultadoCarrito(ResultadoCarrito.Estado.AGOTADO, producto.getNombre(), 0, 0);
        }
        Optional<CarritoItem> existente = carritoItemRepository.findByUsuario_IdUsuarioAndProducto_IdProducto(idUsuario, idProducto);
        CarritoItem item = existente.orElseGet(() -> {
            CarritoItem nuevo = new CarritoItem();
            Usuario usuario = usuarioRepository.findById(idUsuario)
                    .orElseThrow(() -> new IllegalArgumentException("usuario.error.noExiste"));
            nuevo.setUsuario(usuario);
            nuevo.setProducto(producto);
            nuevo.setCantidad(0);
            return nuevo;
        });
        int pedida = item.getCantidad() + Math.max(cantidad, 1);
        int finalCantidad = Math.min(pedida, disponibles);
        item.setCantidad(finalCantidad);
        carritoItemRepository.save(item);
        ResultadoCarrito.Estado estado = pedida > disponibles ? ResultadoCarrito.Estado.LIMITADO : ResultadoCarrito.Estado.AGREGADO;
        return new ResultadoCarrito(estado, producto.getNombre(), finalCantidad, disponibles);
    }

    /* Cambia la cantidad de una línea; con 0 se elimina (HU-08) */
    @Transactional
    public ResultadoCarrito actualizar(Integer idUsuario, Integer idItem, int cantidad) {
        CarritoItem item = carritoItemRepository.findByIdItemAndUsuario_IdUsuario(idItem, idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("carrito.error.noExiste"));
        Producto producto = item.getProducto();
        if (cantidad <= 0) {
            carritoItemRepository.delete(item);
            return new ResultadoCarrito(ResultadoCarrito.Estado.ELIMINADO, producto.getNombre(), 0, 0);
        }
        int disponibles = producto.getExistencias() == null ? 0 : producto.getExistencias();
        if (!producto.isActivo() || disponibles <= 0) {
            return new ResultadoCarrito(ResultadoCarrito.Estado.AGOTADO, producto.getNombre(), item.getCantidad(), 0);
        }
        int finalCantidad = Math.min(cantidad, disponibles);
        item.setCantidad(finalCantidad);
        carritoItemRepository.save(item);
        ResultadoCarrito.Estado estado = cantidad > disponibles ? ResultadoCarrito.Estado.LIMITADO : ResultadoCarrito.Estado.AGREGADO;
        return new ResultadoCarrito(estado, producto.getNombre(), finalCantidad, disponibles);
    }

    @Transactional
    public String eliminar(Integer idUsuario, Integer idItem) {
        CarritoItem item = carritoItemRepository.findByIdItemAndUsuario_IdUsuario(idItem, idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("carrito.error.noExiste"));
        String nombre = item.getProducto().getNombre();
        carritoItemRepository.delete(item);
        return nombre;
    }

    /*
     * Calcula los totales (HU-08). Los precios ya incluyen el IVA del 13 %:
     * subtotal sin IVA = total / 1,13 e IVA = total - subtotal. Las líneas
     * agotadas o desactivadas no suman.
     */
    @Transactional(readOnly = true)
    public ResumenCarrito getResumen(Integer idUsuario) {
        List<CarritoItem> items = carritoItemRepository.findByUsuario_IdUsuarioOrderByIdItemAsc(idUsuario);
        BigDecimal total = BigDecimal.ZERO;
        int unidades = 0;
        boolean conAvisos = false;
        for (CarritoItem item : items) {
            if (!item.isDisponible()) {
                conAvisos = true;
                continue;
            }
            if (item.isExcedeStock()) {
                conAvisos = true;
            }
            int cantidad = Math.min(item.getCantidad(), item.getProducto().getExistencias());
            total = total.add(item.getProducto().getPrecio().multiply(BigDecimal.valueOf(cantidad)));
            unidades += cantidad;
        }
        int porcentajeIva = constanteService.getEntero(ConstanteService.IVA, 13);
        BigDecimal divisor = BigDecimal.ONE.add(BigDecimal.valueOf(porcentajeIva).movePointLeft(2));
        BigDecimal subtotal = total.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal iva = total.subtract(subtotal);

        BigDecimal minimoEnvio = constanteService.getDecimal(ConstanteService.ENVIO_GRATIS, new BigDecimal("40000"));
        BigDecimal falta = minimoEnvio.subtract(total).max(BigDecimal.ZERO);
        int avance = minimoEnvio.signum() == 0 ? 100
                : total.multiply(BigDecimal.valueOf(100)).divide(minimoEnvio, 0, RoundingMode.DOWN).min(BigDecimal.valueOf(100)).intValue();

        return new ResumenCarrito(items, unidades, total, subtotal, iva, porcentajeIva, falta, avance, conAvisos);
    }
}
