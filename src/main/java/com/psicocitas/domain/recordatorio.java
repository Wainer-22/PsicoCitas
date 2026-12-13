package com.psicocitas.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "recordatorio", uniqueConstraints = @UniqueConstraint(name = "uk_aviso_cita",
        columnNames = {"id_cita", "fecha_cita", "canal"}))
public class recordatorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_recordatorio")
    private Integer idRecordatorio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cita", nullable = false)
    private cita cita;

    @Column(name = "fecha_cita", nullable = false)
    private LocalDateTime fechaCita;

    @Column(nullable = false, length = 10)
    private String canal;

    @Column(nullable = false, length = 12)
    private String estado = "PENDIENTE";

    @Column(nullable = false)
    private int intentos;

    @Column(name = "ultimo_intento")
    private LocalDateTime ultimoIntento;

    @Column(length = 255)
    private String mensaje;

    public LocalDateTime getProgramado() {
        return fechaCita.minusHours(24);
    }
}
