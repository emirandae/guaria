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
 * Valor configurable de la aplicación: IVA, monto para envío gratis, intentos
 * de ingreso, minutos de bloqueo, vigencia de los enlaces, etc.
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "constante")
public class Constante implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_constante")
    private Integer idConstante;

    @Column(nullable = false, unique = true, length = 40)
    private String atributo;

    @Column(nullable = false, length = 150)
    private String valor;
}
