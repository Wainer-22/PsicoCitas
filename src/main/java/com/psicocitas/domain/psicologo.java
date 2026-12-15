package com.psicocitas.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "psicologo")
public class psicologo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_psicologo")
    private Integer idPsicologo;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false, unique = true)
    private usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_especialidad", nullable = false)
    private especialidad especialidad;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "psicologo_especialidad",
            joinColumns = @JoinColumn(name = "id_psicologo"),
            inverseJoinColumns = @JoinColumn(name = "id_especialidad"))
    @OrderBy("nombre ASC")
    private Set<especialidad> adicionales = new LinkedHashSet<>();

    @Column(length = 30, unique = true)
    private String numeroColegiado;

    @Column(length = 500)
    private String descripcion;

    @Column(length = 20)
    private String telefono;

    @Column(nullable = false)
    private boolean activo = true;
}
