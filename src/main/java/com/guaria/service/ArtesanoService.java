package com.guaria.service;

import com.guaria.domain.Artesano;
import com.guaria.domain.Provincias;
import com.guaria.dto.ArtesanoForm;
import com.guaria.repository.ArtesanoRepository;
import com.guaria.repository.ProductoRepository;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Perfiles de artesanos (HU-05, HU-18).
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class ArtesanoService {

    /* Resultado de eliminar: se borró, o se ocultó porque tiene productos inactivos */
    public enum ResultadoEliminar {
        ELIMINADO, OCULTADO
    }

    private final ArtesanoRepository artesanoRepository;
    private final ProductoRepository productoRepository;
    private final ImagenService imagenService;

    public ArtesanoService(ArtesanoRepository artesanoRepository, ProductoRepository productoRepository,
            ImagenService imagenService) {
        this.artesanoRepository = artesanoRepository;
        this.productoRepository = productoRepository;
        this.imagenService = imagenService;
    }

    @Transactional(readOnly = true)
    public List<Artesano> getArtesanos() {
        return artesanoRepository.findByActivoTrueOrderByNombreTallerAsc();
    }

    /* Los primeros talleres registrados, para la página de inicio */
    @Transactional(readOnly = true)
    public List<Artesano> getDestacados(int cantidad) {
        return artesanoRepository.findByActivoTrueOrderByIdArtesanoAsc().stream().limit(cantidad).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Artesano> getArtesano(Integer idArtesano) {
        return idArtesano == null ? Optional.empty() : artesanoRepository.findById(idArtesano);
    }

    /* Perfil público: solo artesanos activos (HU-05) */
    @Transactional(readOnly = true)
    public Optional<Artesano> getPerfil(Integer idArtesano) {
        return getArtesano(idArtesano).filter(Artesano::isActivo);
    }

    @Transactional(readOnly = true)
    public long contarActivos() {
        return artesanoRepository.countByActivoTrue();
    }

    @Transactional(readOnly = true)
    public long contarProvincias() {
        return artesanoRepository.contarProvincias();
    }

    /* idArtesano -> productos activos, para el listado del panel */
    @Transactional(readOnly = true)
    public Map<Integer, Long> getProductosActivosPorArtesano() {
        Map<Integer, Long> conteo = new HashMap<>();
        for (Object[] fila : productoRepository.contarActivosPorArtesano()) {
            conteo.put((Integer) fila[0], ((Number) fila[1]).longValue());
        }
        return conteo;
    }

    @Transactional(readOnly = true)
    public boolean existeNombre(String nombreTaller, Integer idArtesano) {
        if (nombreTaller == null) {
            return false;
        }
        return artesanoRepository.findByNombreTaller(nombreTaller.trim())
                .filter(a -> !a.getIdArtesano().equals(idArtesano))
                .isPresent();
    }

    /*
     * Registra o actualiza el perfil (HU-18). La foto solo cambia si se
     * subió una nueva.
     */
    @Transactional
    public Artesano guardar(ArtesanoForm form) throws IOException {
        Artesano artesano;
        if (form.getIdArtesano() != null) {
            artesano = artesanoRepository.findById(form.getIdArtesano())
                    .orElseThrow(() -> new IllegalArgumentException("artesano.error.noExiste"));
        } else {
            artesano = new Artesano();
            artesano.setActivo(true);
        }
        if (!Provincias.esValida(form.getProvincia())) {
            throw new IllegalArgumentException("artesano.error.provincia");
        }
        artesano.setNombreTaller(form.getNombreTaller().trim());
        artesano.setResponsable(limpiar(form.getResponsable()));
        artesano.setProvincia(form.getProvincia());
        artesano.setCanton(form.getCanton().trim());
        artesano.setComunidad(limpiar(form.getComunidad()));
        artesano.setTecnica(form.getTecnica().trim());
        artesano.setHistoria(form.getHistoria().trim());
        artesano = artesanoRepository.save(artesano);

        if (imagenService.tieneArchivo(form.getFoto())) {
            artesano.setRutaImagen(imagenService.guardar(form.getFoto(), "artesano", artesano.getIdArtesano()));
            artesano = artesanoRepository.save(artesano);
        }
        return artesano;
    }

    /*
     * Elimina un artesano (HU-18). Si tiene productos activos no se permite:
     * primero hay que reasignarlos o desactivarlos. Si solo tiene productos
     * inactivos, el perfil se oculta para no perder el historial de esos
     * productos.
     */
    @Transactional
    public ResultadoEliminar eliminar(Integer idArtesano) {
        Artesano artesano = artesanoRepository.findById(idArtesano)
                .orElseThrow(() -> new IllegalArgumentException("artesano.error.noExiste"));
        long activos = productoRepository.countByArtesano_IdArtesanoAndActivoTrue(idArtesano);
        if (activos > 0) {
            throw new ArtesanoConProductosException(artesano.getNombreTaller(), activos);
        }
        if (productoRepository.countByArtesano_IdArtesano(idArtesano) > 0) {
            artesano.setActivo(false);
            artesanoRepository.save(artesano);
            return ResultadoEliminar.OCULTADO;
        }
        artesanoRepository.delete(artesano);
        return ResultadoEliminar.ELIMINADO;
    }

    private static String limpiar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    /* No se puede eliminar: el artesano tiene productos activos */
    public static class ArtesanoConProductosException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        private final String taller;
        private final long productosActivos;

        public ArtesanoConProductosException(String taller, long productosActivos) {
            super("El artesano tiene productos activos");
            this.taller = taller;
            this.productosActivos = productosActivos;
        }

        public String getTaller() {
            return taller;
        }

        public long getProductosActivos() {
            return productosActivos;
        }
    }
}
