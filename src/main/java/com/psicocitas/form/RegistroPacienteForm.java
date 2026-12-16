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

    @NotBlank(message = "{validacion.ingresaTuNombre}")
    @Size(max = 50, message = "{validacion.usaHasta50Caracteres}")
    private String nombre;

    @NotBlank(message = "{validacion.ingresaTusApellidos}")
    @Size(max = 80, message = "{validacion.usaHasta80Caracteres}")
    private String apellidos;

    @NotBlank(message = "{validacion.ingresaTuCorreo}")
    @Email(message = "{validacion.ingresaUnCorreoValido}")
    @Size(max = 120, message = "{validacion.usaHasta120Caracteres}")
    private String correo;

    @NotBlank(message = "{validacion.ingresaTuTelefono}")
    @Size(max = 20, message = "{validacion.usaHasta20Caracteres}")
    @Pattern(regexp = "(?:|\\+?[0-9](?:[ -]?[0-9]){7,14})",
            message = "{validacion.usaDe8A15Digitos}")
    private String telefono;

    public void setTelefono(String telefono) {
        this.telefono = telefono == null ? null : telefono.strip();
    }

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }
}
