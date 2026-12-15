package com.psicocitas.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EspecialidadForm {

    private Integer idEspecialidad;

    @NotBlank(message = "Ingresa el nombre de la especialidad.")
    @Size(max = 100, message = "Usa hasta 100 caracteres.")
    private String nombre;

    @NotBlank(message = "Ingresa una descripción.")
    @Size(max = 500, message = "Usa hasta 500 caracteres.")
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
