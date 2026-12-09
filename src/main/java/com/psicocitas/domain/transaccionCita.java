
package com.psicocitas.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "transaccion_cita")
public class transaccionCita implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_transaccion")
    private Integer idTransaccion;

    @Column(name = "id_cita", nullable = false)
    private Integer idCita;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_cita",
            insertable = false,
            updatable = false,
            nullable = false
    )
    private cita cita;

    @Column(name = "id_usuario", nullable = false)
    private Integer idUsuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "id_usuario",
            insertable = false,
            updatable = false,
            nullable = false
    )
    private usuario usuario;

    @Column(
            name = "tipo_operacion",
            nullable = false,
            length = 30
    )
    private String tipoOperacion;

    @Column(
            name = "fecha_operacion",
            nullable = false
    )
    private LocalDateTime fechaOperacion;

    @Column(name = "fecha_anterior")
    private LocalDate fechaAnterior;

    @Column(name = "hora_anterior")
    private LocalTime horaAnterior;

    @Column(name = "fecha_nueva")
    private LocalDate fechaNueva;

    @Column(name = "hora_nueva")
    private LocalTime horaNueva;

    @Column(
            name = "estado_anterior",
            length = 30
    )
    private String estadoAnterior;

    @Column(
            name = "estado_nuevo",
            nullable = false,
            length = 30
    )
    private String estadoNuevo;
}
