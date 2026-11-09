package com.guaria.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.Data;

/**
 * Categoría del catálogo: café, cerámica, madera, textiles, chocolate y miel,
 * cuidado natural (HU-01).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "categoria")
public class Categoria implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Integer idCategoria;

    @Column(nullable = false, unique = true, length = 50)
    private String nombre;

    /* Nombre corto para la dirección: /catalogo?categoria=ceramica */
    @Column(nullable = false, unique = true, length = 50)
    private String slug;

    /* Prefijo del código interno de los productos, por ejemplo CER-012 */
    @Column(nullable = false, length = 3)
    private String prefijo;

    @Column(length = 255)
    private String descripcion;

    @Column(name = "ruta_imagen", length = 1024)
    private String rutaImagen;

    private boolean activo;
}
