package com.guaria.controller;

import com.guaria.domain.Rol;
import com.guaria.domain.Usuario;
import com.guaria.service.CarritoService;
import com.guaria.service.CategoriaService;
import com.guaria.service.FavoritoService;
import com.guaria.service.PedidoService;
import com.guaria.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Datos que necesitan todas las páginas: las categorías del menú, el usuario
 * con sesión, el contador del carrito y los favoritos marcados. Se calculan
 * aquí para no repetirlos en cada controlador.
 *
 * @author Emilio José Miranda Elizondo
 */
@ControllerAdvice
public class DatosGlobales {

    private static final Logger log = LoggerFactory.getLogger(DatosGlobales.class);

    private final UsuarioService usuarioService;
    private final CategoriaService categoriaService;
    private final CarritoService carritoService;
    private final FavoritoService favoritoService;
    private final PedidoService pedidoService;

    public DatosGlobales(UsuarioService usuarioService, CategoriaService categoriaService,
            CarritoService carritoService, FavoritoService favoritoService, PedidoService pedidoService) {
        this.usuarioService = usuarioService;
        this.categoriaService = categoriaService;
        this.carritoService = carritoService;
        this.favoritoService = favoritoService;
        this.pedidoService = pedidoService;
    }

    @ModelAttribute
    public void agregarDatosGlobales(Model model, HttpServletRequest request) {
        String ruta = request.getRequestURI();
        String consulta = request.getQueryString();
        model.addAttribute("rutaActual", ruta);
        model.addAttribute("urlActual", consulta == null ? ruta : ruta + "?" + consulta);

        model.addAttribute("sesionIniciada", false);
        model.addAttribute("esAdmin", false);
        model.addAttribute("esVendedor", false);
        model.addAttribute("esCliente", false);
        model.addAttribute("cantidadCarrito", 0);
        model.addAttribute("favoritosIds", Collections.emptySet());
        model.addAttribute("pedidosEnRevision", 0L);
        try {
            model.addAttribute("categoriasMenu", categoriaService.getCategorias(true));
            Optional<Usuario> actual = usuarioService.getUsuarioActual();
            if (actual.isPresent()) {
                Usuario usuario = actual.get();
                model.addAttribute("sesionIniciada", true);
                model.addAttribute("usuarioActual", usuario);
                model.addAttribute("esAdmin", usuario.tieneRol(Rol.ADMIN));
                model.addAttribute("esVendedor", usuario.tieneRol(Rol.VENDEDOR) || usuario.tieneRol(Rol.ADMIN));
                model.addAttribute("esCliente", usuario.tieneRol(Rol.USER));
                model.addAttribute("cantidadCarrito", carritoService.contarUnidades(usuario.getIdUsuario()));
                model.addAttribute("favoritosIds", favoritoService.getIdsProductos(usuario.getIdUsuario()));
                // Insignia del menú "Pedidos" del panel: pagos SINPE por verificar (HU-17)
                if (usuario.tieneRol(Rol.VENDEDOR) || usuario.tieneRol(Rol.ADMIN)) {
                    model.addAttribute("pedidosEnRevision", pedidoService.contarEnRevision());
                }
            }
        } catch (RuntimeException e) {
            // Si la base de datos falla, la página de error todavía debe poder mostrarse
            log.warn("No se pudieron cargar los datos del encabezado: {}", e.getMessage());
            model.addAttribute("categoriasMenu", Collections.emptyList());
        }
    }
}
