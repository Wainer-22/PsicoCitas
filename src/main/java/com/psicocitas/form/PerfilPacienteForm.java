package com.psicocitas.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PerfilPacienteForm {

    @NotBlank(message = "Ingresa tu nombre.")
    @Size(max = 50, message = "Usa hasta 50 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa tus apellidos.")
    @Size(max = 80, message = "Usa hasta 80 caracteres.")
    private String apellidos;

    @NotBlank(message = "Ingresa tu correo.")
    @Email(message = "Ingresa un correo válido.")
    @Size(max = 120, message = "Usa hasta 120 caracteres.")
    private String correo;

    @NotBlank(message = "Ingresa tu teléfono.")
    @Size(max = 20, message = "Usa hasta 20 caracteres.")
    private String telefono;

    @NotBlank(message = "Selecciona un canal.")
    @Pattern(regexp = "CORREO|SMS|AMBOS", message = "Selecciona un canal válido.")
    private String canalRecordatorio;

    private String contrasenaActual = "";

    @Pattern(regexp = "(?:|(?=.*[A-Za-z])(?=.*[0-9]).{8,})",
            message = "Usa al menos 8 caracteres con letras y números.")
    private String contrasena = "";

    private String confirmacion = "";

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }
}
