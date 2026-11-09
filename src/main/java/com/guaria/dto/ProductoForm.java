package com.guaria.dto;

import com.guaria.domain.Producto;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * Formulario de producto del panel (HU-16). Las fotos nuevas llegan en
 * "fotos" y las que se quieren quitar en "quitarImagenes".
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
public class ProductoForm {

    private Integer idProducto;

    @NotBlank(message = "{producto.error.nombre}")
    @Size(max = 80, message = "{producto.error.nombre.largo}")
    private String nombre;

    @NotNull(message = "{producto.error.categoria}")
    private Integer idCategoria;

    @NotNull(message = "{producto.error.artesano}")
    private Integer idArtesano;

    @NotNull(message = "{producto.error.precio}")
    @DecimalMin(value = "0", inclusive = false, message = "{producto.error.precio}")
    private BigDecimal precio;

    @NotNull(message = "{producto.error.existencias}")
    @Min(value = 0, message = "{producto.error.existencias}")
    @Max(value = 99999, message = "{producto.error.existencias}")
    private Integer existencias = 0;

    @Size(max = 120, message = "{producto.error.medidas}")
    private String medidas;

    @Size(max = 255, message = "{producto.error.materiales}")
    private String materiales;

    @Size(max = 2000, message = "{producto.error.descripcion}")
    private String descripcion;

    private boolean activo = true;

    private List<MultipartFile> fotos = new ArrayList<>();

    private List<Integer> quitarImagenes = new ArrayList<>();

    public boolean isNuevo() {
        return idProducto == null;
    }

    public static ProductoForm desde(Producto p) {
        ProductoForm f = new ProductoForm();
        f.setIdProducto(p.getIdProducto());
        f.setNombre(p.getNombre());
        f.setIdCategoria(p.getCategoria() != null ? p.getCategoria().getIdCategoria() : null);
        f.setIdArtesano(p.getArtesano() != null ? p.getArtesano().getIdArtesano() : null);
        f.setPrecio(p.getPrecio());
        f.setExistencias(p.getExistencias());
        f.setMedidas(p.getMedidas());
        f.setMateriales(p.getMateriales());
        f.setDescripcion(p.getDescripcion());
        f.setActivo(p.isActivo());
        return f;
    }
}
