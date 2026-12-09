
package com.psicocitas.controller;

import com.psicocitas.domain.horario;
import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.horarioService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/psicologo")
public class horarioController {

    private final horarioService horarioService;
    private final psicologoRepository psicologoRepository;

    private static final List<String> DIAS = List.of(
            "Lunes", "Martes", "Miércoles",
            "Jueves", "Viernes", "Sábado", "Domingo"
    );

    private psicologo obtenerPsicologo(HttpSession sesion) {

        Object idSesion = sesion.getAttribute("idUsuario");

        if (!(idSesion instanceof Integer idUsuario)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        return psicologoRepository
                .findByUsuario_IdUsuario(idUsuario)
                .filter(p -> p.isActivo())
                .filter(p -> p.getUsuario().isActivo())
                .filter(p -> "PSICOLOGO".equals(
                        p.getUsuario().getRol()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Acceso exclusivo para psicologos"));
    }

    @GetMapping("/disponibilidad")
    public String disponibilidad(
            HttpSession sesion,
            Model model) {

        if (sesion.getAttribute("idUsuario") == null) {
            return "redirect:/acceso/login";
        }

        psicologo profesional = obtenerPsicologo(sesion);

        Integer idPsicologo = profesional.getIdPsicologo();

        List<horario> existentes =
                horarioService.getHorarios(idPsicologo);

        List<horario> horarios = new ArrayList<>();

        for (int i = 0; i < DIAS.size(); i++) {

            String dia = DIAS.get(i);

            horario h = existentes.stream()
                    .filter(x -> dia.equalsIgnoreCase(
                            x.getDiaSemana()))
                    .findFirst()
                    .orElse(null);

            if (h == null) {

                h = new horario();
                h.setDiaSemana(dia);
                h.setIdPsicologo(idPsicologo);
                h.setActivo(i < 5);
                h.setHoraInicio(LocalTime.of(9, 0));
                h.setHoraFin(
                        LocalTime.of(i == 4 ? 14 : 18, 0));
                h.setDuracionSesion(50);
            }

            horarios.add(h);
        }

        String nombre =
                profesional.getUsuario().getNombre();

        String apellidos =
                profesional.getUsuario().getApellidos();

        String iniciales =
                nombre.substring(0, 1)
                + apellidos.substring(0, 1);

        Integer duracion = existentes.isEmpty()
                ? 50
                : existentes.get(0).getDuracionSesion();

        model.addAttribute("horarios", horarios);

        model.addAttribute("duracionSesion", duracion);

        model.addAttribute("nombrePsicologo",
                nombre + " " + apellidos);

        model.addAttribute("inicialesPsicologo",
                iniciales.toUpperCase(Locale.ROOT));

        model.addAttribute("especialidadPsicologo",
                profesional.getEspecialidad().getNombre());

        return "psicologo/disponibilidad";
    }

    @PostMapping("/disponibilidad/guardar")
    public String guardar(
            @RequestParam("diaSemana") List<String> dias,
            @RequestParam("horaInicio") List<String> inicios,
            @RequestParam("horaFin") List<String> finales,
            @RequestParam("duracionSesion") Integer duracion,
            @RequestParam(value = "activo",
                    required = false) List<Integer> activos,
            HttpSession sesion,
            RedirectAttributes redirectAttributes) {

        if (sesion.getAttribute("idUsuario") == null) {
            return "redirect:/acceso/login";
        }

        psicologo profesional = obtenerPsicologo(sesion);

        Integer idPsicologo = profesional.getIdPsicologo();

        try {

            if (!dias.equals(DIAS)
                    || inicios.size() != DIAS.size()
                    || finales.size() != DIAS.size()) {

                throw new IllegalArgumentException(
                        "La estructura del horario no es valida");
            }

            if (activos != null
                    && activos.stream().anyMatch(
                            i -> i < 0 || i >= DIAS.size())) {

                throw new IllegalArgumentException(
                        "Los dias seleccionados no son validos");
            }

            List<horario> horarios = new ArrayList<>();

            for (int i = 0; i < dias.size(); i++) {

                horario h = new horario();

                h.setIdPsicologo(idPsicologo);
                h.setDiaSemana(dias.get(i));

                h.setActivo(activos != null
                        && activos.contains(i));

                h.setHoraInicio(
                        LocalTime.parse(inicios.get(i)));

                h.setHoraFin(
                        LocalTime.parse(finales.get(i)));

                h.setDuracionSesion(duracion);

                horarios.add(h);
            }

            horarioService.guardarHorarios(
                    horarios, idPsicologo);

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Horarios guardados correctamente");

        } catch (java.time.DateTimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "El formato de las horas no es valido");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/psicologo/disponibilidad";
    }
}
