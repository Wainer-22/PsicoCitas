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
public class RegistroPacienteForm {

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
    @Pattern(regexp = "(?:|\\+?[0-9](?:[ -]?[0-9]){7,14})",
            message = "Usa de 8 a 15 dígitos, por ejemplo 8888-8888 o +506 8888 8888.")
    private String telefono;

    public void setTelefono(String telefono) {
        this.telefono = telefono == null ? null : telefono.strip();
    }

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }
}
