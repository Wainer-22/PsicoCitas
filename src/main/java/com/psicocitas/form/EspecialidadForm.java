package com.psicocitas.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EspecialidadForm {

    private Integer idEspecialidad;

    @NotBlank(message = "{validacion.ingresaElNombreDeLaEspecialidad}")
    @Size(max = 100, message = "{validacion.usaHasta100Caracteres}")
    private String nombre;

    @NotBlank(message = "{validacion.ingresaUnaDescripcion}")
    @Size(max = 500, message = "{validacion.usaHasta500Caracteres}")
    private String descripcion;

    public void setNombre(String nombre) {
        this.nombre = nombre == null ? null : limpiarNombre(nombre);
    }

    public static String limpiarNombre(String nombre) {
        return nombre.replaceAll("(?U)\\s+", " ").trim();
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion == null ? null : descripcion.replaceAll("(?U)^\\s+|\\s+$", "");
    }
}
