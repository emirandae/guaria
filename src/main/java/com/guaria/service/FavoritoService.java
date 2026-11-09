package com.guaria.service;

import com.guaria.domain.Favorito;
import com.guaria.domain.Producto;
import com.guaria.domain.Usuario;
import com.guaria.repository.FavoritoRepository;
import com.guaria.repository.ProductoRepository;
import com.guaria.repository.UsuarioRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista de favoritos de cada cliente (HU-13).
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class FavoritoService {

    private final FavoritoRepository favoritoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final CorreoService correoService;

    public FavoritoService(FavoritoRepository favoritoRepository, ProductoRepository productoRepository,
            UsuarioRepository usuarioRepository, CorreoService correoService) {
        this.favoritoRepository = favoritoRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.correoService = correoService;
    }

    @Transactional(readOnly = true)
    public List<Favorito> getFavoritos(Integer idUsuario) {
        return favoritoRepository.findByUsuario_IdUsuarioOrderByFechaCreacionDesc(idUsuario);
    }

    /* Ids de los productos marcados, para pintar los corazones */
    @Transactional(readOnly = true)
    public Set<Integer> getIdsProductos(Integer idUsuario) {
        return new HashSet<>(favoritoRepository.idsDeProductos(idUsuario));
    }

    /*
     * Agrega o quita el producto de la lista. Devuelve true si quedó como
     * favorito.
     */
    @Transactional
    public boolean alternar(Integer idUsuario, Integer idProducto) {
        Optional<Favorito> existente = favoritoRepository.findByUsuario_IdUsuarioAndProducto_IdProducto(idUsuario, idProducto);
        if (existente.isPresent()) {
            favoritoRepository.delete(existente.get());
            return false;
        }
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("usuario.error.noExiste"));
        Producto producto = productoRepository.findById(idProducto)
                .filter(Producto::isActivo)
                .orElseThrow(() -> new IllegalArgumentException("producto.error.noExiste"));
        Favorito favorito = new Favorito();
        favorito.setUsuario(usuario);
        favorito.setProducto(producto);
        favoritoRepository.save(favorito);
        return true;
    }

    /*
     * El producto volvió a tener stock: se avisa por correo a cada cliente que
     * lo tiene en favoritos (HU-13). Devuelve cuántos avisos se generaron.
     */
    @Transactional(readOnly = true)
    public int avisarDisponible(Producto producto, String urlBase) {
        int avisos = 0;
        String enlace = urlBase + "/producto/" + producto.getIdProducto();
        for (Favorito favorito : favoritoRepository.findByProducto_IdProducto(producto.getIdProducto())) {
            Usuario usuario = favorito.getUsuario();
            if (!usuario.isActivo()) {
                continue;
            }
            String texto = "Hola " + usuario.getPrimerNombre() + ":\n\n"
                    + "¡Buenas noticias! «" + producto.getNombre() + "», que tienes en tus favoritos, "
                    + "volvió a estar disponible en Guaria.\n\n"
                    + "Míralo aquí: " + enlace + "\n\n"
                    + "Guaria Mercado Artesanal";
            correoService.enviar(usuario.getCorreo(), "Volvió a tener stock: " + producto.getNombre(), texto);
            avisos++;
        }
        return avisos;
    }
}
