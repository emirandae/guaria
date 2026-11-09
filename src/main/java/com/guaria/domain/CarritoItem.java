package com.guaria.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.Data;
import lombok.ToString;

/**
 * Línea del carrito guardado de un cliente (HU-08).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "carrito_item")
public class CarritoItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item")
    private Integer idItem;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    @ToString.Exclude
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "id_producto", nullable = false)
    private Producto producto;

    @Column(nullable = false)
    private int cantidad;

    /* Precio con IVA por la cantidad */
    public BigDecimal getSubtotal() {
        return producto.getPrecio().multiply(BigDecimal.valueOf(cantidad));
    }

    /* El producto sigue a la venta y hay unidades */
    public boolean isDisponible() {
        return producto.isActivo() && !producto.isAgotado();
    }

    /* La cantidad guardada es mayor a lo que queda en bodega */
    public boolean isExcedeStock() {
        return producto.getExistencias() != null && cantidad > producto.getExistencias();
    }
}
