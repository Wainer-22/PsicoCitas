package com.psicocitas.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "paciente")
public class paciente implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_paciente")
    private Integer idPaciente;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", unique = true)
    private usuario usuario;

    @NotBlank
    @Size(max = 50)
    private String nombre;

    @NotBlank
    @Size(max = 80)
    private String apellidos;

    @NotBlank
    @Email
    @Size(max = 120)
    @Column(unique = true, nullable = false)
    private String correo;

    @NotBlank
    @Size(max = 20)
    private String telefono;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "canal_recordatorio", length = 10)
    private String canalRecordatorio;

    public String getCanalRecordatorio() {
        return canalRecordatorio == null ? "CORREO" : canalRecordatorio;
    }
}
