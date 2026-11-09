package com.guaria.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.ToString;

/**
 * Enlace de un solo uso que se envía por correo: activar la cuenta (HU-06) o
 * cambiar la contraseña (HU-07).
 *
 * @author Emilio José Miranda Elizondo
 */
@Data
@Entity
@Table(name = "token")
public class Token implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Tipo {
        ACTIVACION, RECUPERACION
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_token")
    private Integer idToken;

    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    @ToString.Exclude
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Column(nullable = false, unique = true, length = 64)
    private String valor;

    @Column(nullable = false)
    private LocalDateTime expira;

    private boolean usado;

    public boolean isVigente() {
        return !usado && expira != null && expira.isAfter(LocalDateTime.now());
    }
}
