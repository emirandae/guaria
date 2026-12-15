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
import java.time.LocalDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Calificación de 1 a 5 estrellas y comentario de un producto que el cliente
 * recibió (HU-14). Cada cliente califica un producto una sola vez.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "resena")
public class Resena implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resena")
    private Integer idResena;

    @ManyToOne
    @JoinColumn(name = "id_producto", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Producto producto;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Usuario usuario;

    /* Pedido entregado que permite calificar */
    @ManyToOne
    @JoinColumn(name = "id_pedido", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Pedido pedido;

    @Column(nullable = false)
    private int estrellas;

    @Column(length = 500)
    private String comentario;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    /* "Laura Méndez" -> "Laura M." */
    public String getAutor() {
        if (usuario == null || usuario.getNombre() == null || usuario.getNombre().isBlank()) {
            return "";
        }
        String[] partes = usuario.getNombre().trim().split("\\s+");
        return partes.length > 1 ? partes[0] + " " + partes[1].charAt(0) + "." : partes[0];
    }

    /* Provincia a la que se envió el pedido, si fue un envío */
    public String getLugar() {
        return pedido != null && pedido.isEnvio() ? pedido.getProvincia() : null;
    }
}
