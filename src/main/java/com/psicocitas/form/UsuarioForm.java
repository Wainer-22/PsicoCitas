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

    @NotBlank(message = "{validacion.ingresaElNombre}")
    @Size(max = 50, message = "{validacion.usaHasta50Caracteres}")
    private String nombre;

    @NotBlank(message = "{validacion.ingresaLosApellidos}")
    @Size(max = 80, message = "{validacion.usaHasta80Caracteres}")
    private String apellidos;

    @NotBlank(message = "{validacion.ingresaElCorreo}")
    @Email(message = "{validacion.ingresaUnCorreoValido}")
    @Size(max = 120, message = "{validacion.usaHasta120Caracteres}")
    private String correo;

    @NotBlank(message = "{validacion.seleccionaUnRol}")
    @Pattern(regexp = "PACIENTE|PSICOLOGO|ADMINISTRADOR", message = "{validacion.seleccionaUnRolValido}")
    private String rol;

    private boolean activo = true;

    @Pattern(regexp = "(?:|(?=.*[\\p{L}])(?=.*[0-9]).{8,})",
            message = "{acceso.usaAlMenos8CaracteresCon}")
    private String contrasena = "";

    @Size(max = 20, message = "{validacion.usaHasta20Caracteres}")
    private String telefono;

    private Integer idEspecialidad;
    private Set<Integer> adicionales = new LinkedHashSet<>();

    @Size(max = 20, message = "{validacion.usaHasta20Caracteres}")
    private String telefonoProfesional;

    @Size(max = 30, message = "{validacion.usaHasta30Caracteres}")
    private String numeroColegiado;

    @Size(max = 500, message = "{validacion.usaHasta500Caracteres}")
    private String descripcion;

    public void setCorreo(String correo) {
        this.correo = correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }
}
