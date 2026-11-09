package com.guaria.service;

import com.guaria.domain.Artesano;
import com.guaria.domain.Categoria;
import com.guaria.domain.Producto;
import com.guaria.domain.ProductoImagen;
import com.guaria.domain.Provincias;
import com.guaria.dto.ConteoProvincia;
import com.guaria.dto.FiltroCatalogo;
import com.guaria.dto.FiltroPanel;
import com.guaria.dto.KpisPanel;
import com.guaria.dto.ProductoForm;
import com.guaria.dto.ProductoGuardado;
import com.guaria.dto.Sugerencia;
import com.guaria.dto.Url;
import com.guaria.repository.ArtesanoRepository;
import com.guaria.repository.CategoriaRepository;
import com.guaria.repository.ProductoRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Catálogo público (HU-01 a HU-04) y administración de productos (HU-16).
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class ProductoService {

    private static final int POR_PAGINA_PANEL = 10;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ArtesanoRepository artesanoRepository;
    private final ImagenService imagenService;
    private final FavoritoService favoritoService;
    private final ConstanteService constanteService;

    public ProductoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
            ArtesanoRepository artesanoRepository, ImagenService imagenService,
            FavoritoService favoritoService, ConstanteService constanteService) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.artesanoRepository = artesanoRepository;
        this.imagenService = imagenService;
        this.favoritoService = favoritoService;
        this.constanteService = constanteService;
    }

    // ------------------------------------------------------------ catálogo público
    /*
     * Busca en el catálogo con todos los filtros a la vez (HU-03). Se piden
     * 12 productos por página (HU-01).
     */
    @Transactional(readOnly = true)
    public Page<Producto> buscarCatalogo(FiltroCatalogo filtro, Categoria categoria) {
        int porPagina = constanteService.getEntero(ConstanteService.POR_PAGINA, 12);
        int pagina = Math.max(filtro.getPagina(), 1) - 1;
        Pageable pageable = PageRequest.of(pagina, porPagina, orden(filtro.getOrden()));

        List<String> provincias = new ArrayList<>();
        if (filtro.getProvincia() != null) {
            for (String p : filtro.getProvincia()) {
                if (Provincias.esValida(p)) {
                    provincias.add(p);
                }
            }
        }
        boolean todas = provincias.isEmpty();
        if (todas) {
            provincias.add("-");  // la lista no puede ir vacía en el IN
        }

        BigDecimal minimo = filtro.getMin();
        BigDecimal maximo = filtro.getMax();
        if (minimo != null && maximo != null && minimo.compareTo(maximo) > 0) {
            filtro.setMin(maximo);
            filtro.setMax(minimo);
            minimo = filtro.getMin();
            maximo = filtro.getMax();
        }

        return productoRepository.buscarCatalogo(
                categoria == null ? null : categoria.getIdCategoria(),
                patron(filtro),
                todas, provincias, minimo, maximo, filtro.isDisponible(), pageable);
    }

    /* Provincias con productos para la categoría o búsqueda actual (HU-03) */
    @Transactional(readOnly = true)
    public List<ConteoProvincia> contarPorProvincia(FiltroCatalogo filtro, Categoria categoria) {
        List<ConteoProvincia> conteo = new ArrayList<>();
        for (Object[] fila : productoRepository.contarPorProvincia(
                categoria == null ? null : categoria.getIdCategoria(), patron(filtro))) {
            conteo.add(new ConteoProvincia((String) fila[0], ((Number) fila[1]).longValue()));
        }
        return conteo;
    }

    /* Orden de la lista: novedad, precio o calificación (HU-03) */
    private Sort orden(String orden) {
        if (orden == null) {
            orden = "novedad";
        }
        return switch (orden) {
            case "precio-asc" -> Sort.by(Sort.Order.asc("precio"), Sort.Order.asc("idProducto"));
            case "precio-desc" -> Sort.by(Sort.Order.desc("precio"), Sort.Order.asc("idProducto"));
            case "calificacion" -> Sort.by(Sort.Order.desc("calificacion"), Sort.Order.desc("numResenas"));
            default -> Sort.by(Sort.Order.desc("fechaCreacion"), Sort.Order.desc("idProducto"));
        };
    }

    private String patron(FiltroCatalogo filtro) {
        return filtro.isBuscando() ? "%" + filtro.getTexto() + "%" : null;
    }

    @Transactional(readOnly = true)
    public List<Producto> getRecientes() {
        return productoRepository.findTop4ByActivoTrueOrderByFechaCreacionDescIdProductoDesc();
    }

    /* Detalle público: solo productos activos de artesanos activos (HU-04, HU-16) */
    @Transactional(readOnly = true)
    public Optional<Producto> getDetalle(Integer idProducto) {
        if (idProducto == null) {
            return Optional.empty();
        }
        return productoRepository.findById(idProducto)
                .filter(p -> p.isActivo() && p.getArtesano().isActivo());
    }

    /* Productos del artesano para su perfil (HU-05) */
    @Transactional(readOnly = true)
    public List<Producto> getDelArtesano(Integer idArtesano) {
        return productoRepository.findByArtesano_IdArtesanoAndActivoTrueOrderByFechaCreacionDesc(idArtesano);
    }

    /* "Más de este taller" en el detalle */
    @Transactional(readOnly = true)
    public List<Producto> getMasDelArtesano(Producto producto, int cantidad) {
        return getDelArtesano(producto.getArtesano().getIdArtesano()).stream()
                .filter(p -> !p.getIdProducto().equals(producto.getIdProducto()))
                .limit(cantidad)
                .toList();
    }

    /*
     * Hasta 5 sugerencias para el buscador (HU-02): primero productos, luego
     * un taller y una región, y se completa con lo que sobre.
     */
    @Transactional(readOnly = true)
    public List<Sugerencia> getSugerencias(String q) {
        List<Sugerencia> resultado = new ArrayList<>();
        if (q == null || q.trim().length() < FiltroCatalogo.MINIMO_BUSQUEDA) {
            return resultado;
        }
        String texto = q.trim();

        List<Sugerencia> productos = new ArrayList<>();
        for (Producto p : productoRepository.findTop5ByActivoTrueAndNombreContainingOrderByNombreAsc(texto)) {
            if (p.getArtesano().isActivo()) {
                productos.add(new Sugerencia(p.getNombre(), p.getCategoria().getNombre(),
                        "/producto/" + p.getIdProducto()));
            }
        }
        List<Sugerencia> talleres = new ArrayList<>();
        for (Artesano a : artesanoRepository.findTop3ByActivoTrueAndNombreTallerContainingOrderByNombreTallerAsc(texto)) {
            talleres.add(new Sugerencia(a.getNombreTaller(), "Artesano · " + a.getOrigen(),
                    "/artesano/" + a.getIdArtesano()));
        }
        List<Sugerencia> regiones = new ArrayList<>();
        String normal = normalizar(texto);
        for (String provincia : Provincias.TODAS) {
            if (normalizar(provincia).contains(normal)) {
                regiones.add(new Sugerencia(provincia, "Región", urlBusqueda(provincia)));
            }
        }
        for (Object[] fila : artesanoRepository.buscarLugares("%" + texto + "%")) {
            String canton = (String) fila[0];
            if (regiones.stream().noneMatch(s -> s.texto().equals(canton))) {
                regiones.add(new Sugerencia(canton, "Región · " + fila[1], urlBusqueda(canton)));
            }
        }

        tomar(productos, resultado, 3);
        tomar(talleres, resultado, 1);
        tomar(regiones, resultado, 1);
        tomar(productos, resultado, 5);
        tomar(talleres, resultado, 5);
        tomar(regiones, resultado, 5);
        return resultado;
    }

    private static void tomar(List<Sugerencia> origen, List<Sugerencia> destino, int hasta) {
        while (!origen.isEmpty() && destino.size() < 5 && hasta > 0) {
            destino.add(origen.remove(0));
            hasta--;
        }
    }

    private static String urlBusqueda(String texto) {
        return Url.de("/catalogo").param("q", texto).toString();
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------ panel (HU-16)
    @Transactional(readOnly = true)
    public Page<Producto> buscarPanel(FiltroPanel filtro) {
        int pagina = Math.max(filtro.getPagina(), 1) - 1;
        String texto = filtro.getTextoLimpio() == null ? null : "%" + filtro.getTextoLimpio() + "%";
        return productoRepository.buscarPanel(texto, filtro.getIdCategoria(), filtro.getActivo(),
                filtro.isStockBajo(), Producto.STOCK_BAJO,
                PageRequest.of(pagina, POR_PAGINA_PANEL, Sort.by("nombre")));
    }

    @Transactional(readOnly = true)
    public KpisPanel getKpis() {
        return new KpisPanel(
                productoRepository.countByActivoTrue(),
                productoRepository.countByActivoTrueAndExistenciasBetween(1, Producto.STOCK_BAJO),
                productoRepository.countByActivoTrueAndExistencias(0),
                productoRepository.countByActivoFalse());
    }

    @Transactional(readOnly = true)
    public Optional<Producto> getProducto(Integer idProducto) {
        return idProducto == null ? Optional.empty() : productoRepository.findById(idProducto);
    }

    @Transactional(readOnly = true)
    public List<Producto> getProductosDeArtesano(Integer idArtesano) {
        return productoRepository.findByArtesano_IdArtesanoOrderByNombreAsc(idArtesano);
    }

    public int getMaximoFotos() {
        return constanteService.getEntero(ConstanteService.FOTOS_MAXIMO, 5);
    }

    /* Cuántas fotos tendrá el producto después de guardar el formulario */
    @Transactional(readOnly = true)
    public int contarFotosFinales(ProductoForm form) {
        int total = 0;
        if (form.getIdProducto() != null) {
            Optional<Producto> actual = productoRepository.findById(form.getIdProducto());
            if (actual.isPresent()) {
                for (ProductoImagen img : actual.get().getImagenes()) {
                    if (form.getQuitarImagenes() == null || !form.getQuitarImagenes().contains(img.getIdImagen())) {
                        total++;
                    }
                }
            }
        }
        if (form.getFotos() != null) {
            for (MultipartFile archivo : form.getFotos()) {
                if (imagenService.tieneArchivo(archivo)) {
                    total++;
                }
            }
        }
        return total;
    }

    /*
     * Crea o actualiza un producto con sus fotos (HU-16). Si el producto
     * estaba agotado y vuelve a tener stock, avisa por correo a quienes lo
     * tienen en favoritos (HU-13).
     */
    @Transactional
    public ProductoGuardado guardar(ProductoForm form, String urlBase) throws IOException {
        Producto producto;
        boolean estabaAgotado = false;
        if (form.getIdProducto() != null) {
            producto = productoRepository.findById(form.getIdProducto())
                    .orElseThrow(() -> new IllegalArgumentException("producto.error.noExiste"));
            estabaAgotado = producto.isAgotado();
        } else {
            producto = new Producto();
            producto.setCalificacion(BigDecimal.ZERO);
            producto.setNumResenas(0);
        }

        Categoria categoria = categoriaRepository.findById(form.getIdCategoria())
                .orElseThrow(() -> new IllegalArgumentException("producto.error.categoria"));
        Artesano artesano = artesanoRepository.findById(form.getIdArtesano())
                .filter(Artesano::isActivo)
                .orElseThrow(() -> new IllegalArgumentException("producto.error.artesano"));

        producto.setNombre(form.getNombre().trim());
        producto.setCategoria(categoria);
        producto.setArtesano(artesano);
        producto.setPrecio(form.getPrecio());
        producto.setExistencias(form.getExistencias());
        producto.setMedidas(limpiar(form.getMedidas()));
        producto.setMateriales(limpiar(form.getMateriales()));
        producto.setDescripcion(limpiar(form.getDescripcion()));
        producto.setActivo(form.isActivo());

        if (form.getQuitarImagenes() != null && !form.getQuitarImagenes().isEmpty()) {
            producto.getImagenes().removeIf(img -> form.getQuitarImagenes().contains(img.getIdImagen()));
        }
        producto = productoRepository.save(producto);

        if (form.getFotos() != null) {
            for (MultipartFile archivo : form.getFotos()) {
                if (imagenService.tieneArchivo(archivo)) {
                    ProductoImagen imagen = new ProductoImagen();
                    imagen.setProducto(producto);
                    imagen.setRutaImagen(imagenService.guardar(archivo, "producto", producto.getIdProducto()));
                    imagen.setOrden(producto.getImagenes().size() + 1);
                    producto.getImagenes().add(imagen);
                }
            }
        }
        int orden = 1;
        for (ProductoImagen imagen : producto.getImagenes()) {
            imagen.setOrden(orden++);
        }
        producto = productoRepository.save(producto);

        int avisos = 0;
        if (estabaAgotado && !producto.isAgotado() && producto.isActivo()) {
            avisos = favoritoService.avisarDisponible(producto, urlBase);
        }
        return new ProductoGuardado(producto, avisos);
    }

    /*
     * Activa o desactiva un producto (HU-16). Un producto inactivo no aparece
     * en el catálogo, pero no se borra para conservar los pedidos anteriores.
     */
    @Transactional
    public Producto alternarActivo(Integer idProducto) {
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new IllegalArgumentException("producto.error.noExiste"));
        producto.setActivo(!producto.isActivo());
        return productoRepository.save(producto);
    }

    private static String limpiar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
