package com.psicocitas.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "cita")
public class cita implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cita")
    private Integer idCita;

    @Column(name = "id_paciente", nullable = false)
    private Integer idPaciente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "id_paciente",
        insertable = false,
        updatable = false,
        nullable = false
    )
    private paciente paciente;

    @Column(name = "id_psicologo", nullable = false)
    private Integer idPsicologo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "id_psicologo",
        insertable = false,
        updatable = false,
        nullable = false
    )
    private psicologo psicologo;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime hora;

    @Column(name = "duracion_sesion")
    private Integer duracionSesion;

    @Column(nullable = false)
    private String modalidad;

    @Column(nullable = false)
    private String estado = "PROGRAMADA";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "estado",
        referencedColumnName = "nombre",
        insertable = false,
        updatable = false
    )
    private estadoCita estadoDetalle;

    @Column(name = "motivo_cancelacion", length = 50)
    private String motivoCancelacion;

    @Column(name = "comentario_cancelacion", length = 300)
    private String comentarioCancelacion;

    @Column(name = "enlace_sesion", length = 500)
    private String enlaceSesion;
}