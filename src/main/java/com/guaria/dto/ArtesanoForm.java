package com.guaria.dto;

import com.guaria.domain.Artesano;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * Formulario del perfil de un artesano en el panel (HU-18).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class ArtesanoForm {

    public static final int MAXIMO_HISTORIA = 600;

    private Integer idArtesano;

    @NotBlank(message = "{artesano.error.taller}")
    @Size(max = 80, message = "{artesano.error.taller.largo}")
    private String nombreTaller;

    @Size(max = 120, message = "{artesano.error.responsable}")
    private String responsable;

    @NotBlank(message = "{artesano.error.provincia}")
    private String provincia;

    @NotBlank(message = "{artesano.error.canton}")
    @Size(max = 50, message = "{artesano.error.canton}")
    private String canton;

    @Size(max = 80, message = "{artesano.error.comunidad}")
    private String comunidad;

    @NotBlank(message = "{artesano.error.tecnica}")
    @Size(max = 120, message = "{artesano.error.tecnica}")
    private String tecnica;

    @NotBlank(message = "{artesano.error.historia}")
    @Size(max = MAXIMO_HISTORIA, message = "{artesano.error.historia.largo}")
    private String historia;

    /* Foto actual (si ya existe) y foto nueva */
    private String rutaImagen;

    private MultipartFile foto;

    public boolean isNuevo() {
        return idArtesano == null;
    }

    public static ArtesanoForm desde(Artesano a) {
        ArtesanoForm f = new ArtesanoForm();
        f.setIdArtesano(a.getIdArtesano());
        f.setNombreTaller(a.getNombreTaller());
        f.setResponsable(a.getResponsable());
        f.setProvincia(a.getProvincia());
        f.setCanton(a.getCanton());
        f.setComunidad(a.getComunidad());
        f.setTecnica(a.getTecnica());
        f.setHistoria(a.getHistoria());
        f.setRutaImagen(a.getRutaImagen());
        return f;
    }
}
