package com.psicocitas.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@RequiredArgsConstructor
public class EnlacesIdioma {

    private final HttpServletRequest request;

    public String cambiar(String idioma) {
        // Conservar filtros de consulta sin reenviar datos de formularios POST.
        if ("GET".equals(request.getMethod())) {
            return UriComponentsBuilder.newInstance().query(request.getQueryString())
                    .replaceQueryParam("lang", idioma).build().toUriString();
        }
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        String destino = switch (ruta) {
            case "/paciente/guardar" -> "/paciente/registro";
            case "/paciente/perfil/guardar" -> "/paciente/perfil";
            case "/administrador/usuarios/guardar" -> "/administrador/usuarios";
            case "/administrador/especialidades/guardar" -> "/administrador/especialidades";
            case "/psicologo/notas/guardar" -> "/psicologo/notas";
            case "/psicologo/disponibilidad/guardar", "/psicologo/disponibilidad/confirmar" -> "/psicologo/disponibilidad";
            case "/psicologo/bloqueos/guardar", "/psicologo/bloqueos/cancelar-cita" -> "/psicologo/bloqueos";
            default -> "/acceso/inicio";
        };
        return request.getContextPath() + destino + "?lang=" + idioma;
    }
}
