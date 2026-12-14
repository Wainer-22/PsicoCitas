package com.psicocitas.controller;

import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.horarioService;
import com.psicocitas.service.horarioService.Franja;
import com.psicocitas.service.horarioService.Revision;
import com.psicocitas.service.horarioService.Semana;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/psicologo/disponibilidad")
public class horarioController {

    private final horarioService horarios;
    private final psicologoRepository profesionales;
    private static final String PENDIENTE = "revisionHorario";
    private static final String VOLVER = "redirect:/psicologo/disponibilidad";
    private record Pendiente(String clave, Revision revision) {}

    private psicologo obtenerPsicologo(Integer idUsuario) {
        return profesionales.findByUsuario_IdUsuario(idUsuario)
                .filter(p -> p.isActivo() && p.getUsuario().isActivo() && "PSICOLOGO".equals(p.getUsuario().getRol()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    @ModelAttribute("tokenHorario")
    public String token(HttpSession sesion, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        synchronized (sesion) {
            if (sesion.getAttribute("tokenHorario") == null) {
                sesion.setAttribute("tokenHorario", UUID.randomUUID().toString());
            }
            return (String) sesion.getAttribute("tokenHorario");
        }
    }

    private void verificar(HttpSession sesion, String token) {
        if (token == null || !token.equals(sesion.getAttribute("tokenHorario"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private String mostrar(Integer usuario, Semana semana, Model model) {
        var perfil = obtenerPsicologo(usuario);
        var cuenta = perfil.getUsuario();
        model.addAttribute("nombrePsicologo", cuenta.getNombre() + " " + cuenta.getApellidos());
        model.addAttribute("inicialesPsicologo", (cuenta.getNombre().substring(0, 1)
                + cuenta.getApellidos().substring(0, 1)).toUpperCase(Locale.ROOT));
        model.addAttribute("especialidadPsicologo", perfil.getEspecialidad().getNombre());
        model.addAttribute("dias", horarioService.DIAS);
        model.addAttribute("semana", semana);
        model.addAttribute("duracionSesion", semana.duracion());
        return "psicologo/disponibilidad";
    }

    @GetMapping
    public String disponibilidad(@SessionAttribute Integer idUsuario, Model model) {
        return mostrar(idUsuario, horarios.consultar(idUsuario), model);
    }

    @PostMapping("/guardar")
    public String guardar(@SessionAttribute Integer idUsuario,
            @RequestParam(required = false) String token,
            @RequestParam("diaSemana") List<String> dias,
            @RequestParam("horaInicio") List<String> inicios,
            @RequestParam("horaFin") List<String> finales,
            @RequestParam("duracionSesion") int duracion,
            @RequestParam(value = "activo", required = false) List<Integer> activos,
            HttpSession sesion, Model model, RedirectAttributes mensajes) {
        verificar(sesion, token);
        sesion.removeAttribute(PENDIENTE);
        Semana semana = null;
        try {
            if (dias.size() != inicios.size() || dias.size() != finales.size()
                    || !dias.containsAll(horarioService.DIAS) || !horarioService.DIAS.containsAll(dias)
                    || (activos != null && activos.stream().anyMatch(i -> i == null || i < 0 || i >= 7))) {
                throw new IllegalArgumentException("Revisa los siete días de la semana.");
            }
            var franjas = new ArrayList<Franja>();
            for (int i = 0; i < dias.size(); i++) {
                var dia = dias.get(i);
                boolean activo = activos != null && activos.contains(horarioService.DIAS.indexOf(dia));
                franjas.add(new Franja(dia, activo, LocalTime.parse(inicios.get(i)), LocalTime.parse(finales.get(i))));
            }
            semana = new Semana(duracion, franjas);
            var revision = horarios.guardarHorarios(idUsuario, semana, null);
            if (revision.conflictos().isEmpty()) {
                mensajes.addFlashAttribute("mensaje", "Horario semanal guardado correctamente.");
                return VOLVER;
            }
            String clave = UUID.randomUUID().toString();
            sesion.setAttribute(PENDIENTE, new Pendiente(clave, revision));
            model.addAttribute("revision", clave);
            model.addAttribute("conflictos", revision.conflictos());
        } catch (DateTimeParseException e) {
            model.addAttribute("error", "Indica las horas de inicio y fin en formato de 24 horas.");
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        return mostrar(idUsuario, semana == null ? horarios.consultar(idUsuario) : semana, model);
    }

    @PostMapping("/confirmar")
    public String confirmar(@SessionAttribute Integer idUsuario, HttpSession sesion,
            @RequestParam(required = false) String token, @RequestParam String revision,
            @RequestParam String decision, RedirectAttributes mensajes) {
        verificar(sesion, token);
        Revision aprobada;
        synchronized (sesion) {
            if (!(sesion.getAttribute(PENDIENTE) instanceof Pendiente p) || !p.clave().equals(revision)) {
                mensajes.addFlashAttribute("error", "La revisión ya no está disponible. Vuelve a revisar tu horario.");
                return VOLVER;
            }
            aprobada = p.revision();
            sesion.removeAttribute(PENDIENTE);
        }
        if (!"confirmar".equals(decision)) {
            mensajes.addFlashAttribute("mensaje", "Se conservaron el horario y las citas originales.");
            return VOLVER;
        }
        try {
            horarios.guardarHorarios(idUsuario, aprobada.propuesta(), aprobada);
            mensajes.addFlashAttribute("mensaje", "Horario guardado. Citas canceladas: " + aprobada.conflictos().size());
        } catch (IllegalArgumentException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return VOLVER;
    }
}
