package com.guaria.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Producto del catálogo. El precio ya incluye el IVA (HU-04, HU-16).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "producto")
public class Producto implements Serializable {

    private static final long serialVersionUID = 1L;

    /* Con esta cantidad o menos se muestra "Quedan X" y "Stock bajo" */
    public static final int STOCK_BAJO = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Integer idProducto;

    @ManyToOne
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    @ManyToOne
    @JoinColumn(name = "id_artesano", nullable = false)
    private Artesano artesano;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(length = 255)
    private String materiales;

    @Column(length = 120)
    private String medidas;

    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal precio;

    @Column(nullable = false)
    private Integer existencias;

    @Column(precision = 2, scale = 1)
    private BigDecimal calificacion;

    @Column(name = "num_resenas")
    private Integer numResenas;

    private boolean activo;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    /* Fotos del producto en el orden en que se muestran (máximo 5) */
    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<ProductoImagen> imagenes = new ArrayList<>();

    /* Primera foto, la que se usa en las tarjetas del catálogo */
    public String getPortada() {
        if (imagenes == null || imagenes.isEmpty()) {
            return "/img/sin-foto.svg";
        }
        return imagenes.get(0).getRutaImagen();
    }

    public boolean isAgotado() {
        return existencias == null || existencias <= 0;
    }

    /* Quedan entre 1 y 3 unidades */
    public boolean isStockBajo() {
        return existencias != null && existencias > 0 && existencias <= STOCK_BAJO;
    }

    /* Calificación para mostrar: "4,8" */
    public String getNotaTexto() {
        if (calificacion == null) {
            return "";
        }
        return calificacion.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /* Estrellas llenas de 0 a 5 (redondeo al entero más cercano) */
    public int getEstrellas() {
        return calificacion == null ? 0 : calificacion.setScale(0, RoundingMode.HALF_UP).intValue();
    }

    /* Código interno para el panel: CER-012 */
    public String getCodigo() {
        String prefijo = categoria != null ? categoria.getPrefijo() : "GUA";
        return String.format("%s-%03d", prefijo, idProducto == null ? 0 : idProducto);
    }
}
