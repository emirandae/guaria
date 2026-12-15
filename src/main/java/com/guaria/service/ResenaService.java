package com.guaria.service;

import com.guaria.domain.Pedido;
import com.guaria.domain.Producto;
import com.guaria.domain.Resena;
import com.guaria.domain.Usuario;
import com.guaria.dto.ResenaForm;
import com.guaria.dto.ResumenResenas;
import com.guaria.repository.PedidoRepository;
import com.guaria.repository.ProductoRepository;
import com.guaria.repository.ResenaRepository;
import com.guaria.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reseñas de productos (HU-14). Solo califica quien tiene un pedido entregado
 * con ese producto, una vez por producto. La calificación y la cantidad de
 * reseñas del producto se recalculan con cada reseña nueva.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class ResenaService {

    private final ResenaRepository resenaRepository;
    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public ResenaService(ResenaRepository resenaRepository, PedidoRepository pedidoRepository,
            ProductoRepository productoRepository, UsuarioRepository usuarioRepository) {
        this.resenaRepository = resenaRepository;
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public boolean yaCalifico(Integer idUsuario, Integer idProducto) {
        return resenaRepository.existsByUsuario_IdUsuarioAndProducto_IdProducto(idUsuario, idProducto);
    }

    /* Pedido entregado que permite calificar el producto, si todavía no lo calificó */
    @Transactional(readOnly = true)
    public Optional<Pedido> pedidoParaCalificar(Integer idUsuario, Integer idProducto) {
        if (yaCalifico(idUsuario, idProducto)) {
            return Optional.empty();
        }
        return pedidoRepository.entregadosConProducto(idUsuario, idProducto).stream().findFirst();
    }

    @Transactional
    public Resena guardar(Integer idUsuario, Integer idProducto, ResenaForm form) {
        Pedido pedido = pedidoParaCalificar(idUsuario, idProducto)
                .orElseThrow(() -> new NegocioException("resena.error.noPuede"));
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new NegocioException("producto.error.noExiste"));
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new NegocioException("usuario.error.noExiste"));
        Resena resena = new Resena();
        resena.setProducto(producto);
        resena.setUsuario(usuario);
        resena.setPedido(pedido);
        resena.setEstrellas(form.getEstrellas());
        String comentario = form.getComentario() == null ? null : form.getComentario().trim();
        resena.setComentario(comentario == null || comentario.isEmpty() ? null : comentario);
        resena.setFechaCreacion(LocalDateTime.now());
        resenaRepository.save(resena);

        // El promedio y la cantidad salen de la tabla de reseñas
        Double promedio = resenaRepository.promedio(idProducto);
        producto.setCalificacion(promedio == null ? BigDecimal.ZERO
                : BigDecimal.valueOf(promedio).setScale(1, RoundingMode.HALF_UP));
        producto.setNumResenas((int) resenaRepository.countByProducto_IdProducto(idProducto));
        return resena;
    }

    /* Promedio, cantidad y cuántas reseñas hay de 5, 4, 3, 2 y 1 estrellas */
    @Transactional(readOnly = true)
    public ResumenResenas resumen(Integer idProducto) {
        long[] cantidades = new long[5];
        long total = 0;
        for (Object[] fila : resenaRepository.contarPorEstrellas(idProducto)) {
            int estrellas = ((Number) fila[0]).intValue();
            long cantidad = ((Number) fila[1]).longValue();
            if (estrellas >= 1 && estrellas <= 5) {
                cantidades[5 - estrellas] = cantidad;
                total += cantidad;
            }
        }
        Double promedio = resenaRepository.promedio(idProducto);
        BigDecimal valor = promedio == null ? BigDecimal.ZERO : BigDecimal.valueOf(promedio).setScale(1, RoundingMode.HALF_UP);
        return new ResumenResenas(valor.toPlainString().replace('.', ','),
                valor.setScale(0, RoundingMode.HALF_UP).intValue(), total, cantidades);
    }

    /* Las más recientes primero */
    @Transactional(readOnly = true)
    public List<Resena> recientes(Integer idProducto, int cantidad) {
        return resenaRepository.findByProducto_IdProductoOrderByFechaCreacionDescIdResenaDesc(idProducto,
                PageRequest.of(0, cantidad));
    }
}
