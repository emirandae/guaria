package com.guaria.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * Perfil de un artesano o taller (HU-05, HU-18).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "artesano")
public class Artesano implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_artesano")
    private Integer idArtesano;

    @Column(name = "nombre_taller", nullable = false, unique = true, length = 80)
    private String nombreTaller;

    @Column(length = 120)
    private String responsable;

    @Column(nullable = false, length = 20)
    private String provincia;

    @Column(nullable = false, length = 50)
    private String canton;

    @Column(length = 80)
    private String comunidad;

    @Column(nullable = false, length = 120)
    private String tecnica;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String historia;

    @Column(name = "ruta_imagen", length = 1024)
    private String rutaImagen;

    private boolean activo;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    /* "Santa Cruz, Guanacaste" */
    public String getUbicacion() {
        return canton + ", " + provincia;
    }

    /* "Guaitil, Guanacaste": la comunidad si existe, si no el cantón */
    public String getOrigen() {
        String lugar = (comunidad != null && !comunidad.isBlank()) ? comunidad : canton;
        return lugar + ", " + provincia;
    }

    /* Iniciales para el avatar del panel: "Taller Barro Vivo" -> "BV" */
    public String getIniciales() {
        if (nombreTaller == null || nombreTaller.isBlank()) {
            return "?";
        }
        String[] partes = nombreTaller.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = partes.length - 1; i >= 0 && sb.length() < 2; i--) {
            String parte = partes[i];
            if (parte.length() > 2 || i == 0) {
                sb.insert(0, Character.toUpperCase(parte.charAt(0)));
            }
        }
        return sb.toString();
    }

    /* La historia separada en párrafos para mostrarla en el perfil */
    public List<String> getParrafos() {
        List<String> parrafos = new ArrayList<>();
        if (historia != null) {
            for (String parrafo : historia.split("\\r?\\n\\s*\\r?\\n|\\r?\\n")) {
                if (!parrafo.isBlank()) {
                    parrafos.add(parrafo.trim());
                }
            }
        }
        return parrafos;
    }
}
