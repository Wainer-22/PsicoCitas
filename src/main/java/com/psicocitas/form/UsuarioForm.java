package com.psicocitas.form;

import jakarta.validation.constraints.*;
import java.util.Locale;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioForm {

    private Integer idUsuario;

    @NotBlank(message = "Ingresa el nombre.")
    @Size(max = 50, message = "Usa hasta 50 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa los apellidos.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String apellidos;

    @NotBlank(message = "Ingresa el correo.")
    @Email(message = "Ingresa un correo válido.")
    @Size(max = 120, message = "Usa hasta 120 caracteres.")
    private String correo;

    @NotBlank(message = "Selecciona un rol.")
    @Pattern(regexp = "PACIENTE|PSICOLOGO|ADMINISTRADOR", message = "Selecciona un rol válido.")
    private String rol;

    private boolean activo = true;

    @Pattern(regexp = "(?:|(?=.*[\\p{L}])(?=.*[0-9]).{8,})",
            message = "Usa al menos 8 caracteres con letras y números.")
    private String contrasena = "";

    @Size(max = 20, message = "Usa hasta 20 caracteres.")
    private String telefono;

    private Integer idEspecialidad;
    private Set<Integer> adicionales = new LinkedHashSet<>();

    @Size(max = 20, message = "Usa hasta 20 caracteres.")
    private String telefonoProfesional;

    @Size(max = 30, message = "Usa hasta 30 caracteres.")
    private String numeroColegiado;

    @Size(max = 500, message = "Usa hasta 500 caracteres.")
    private String descripcion;

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }
}
