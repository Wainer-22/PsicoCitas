package com.psicocitas.controller;

import com.psicocitas.service.psicologoService;
import com.psicocitas.service.reservaService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/paciente/reservar")
public class disponibilidadPacienteController {

    private final reservaService reservaService;
    private final psicologoService psicologoService;

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final String VISTA = "paciente/reservar";

    @ModelAttribute
    public void preparar(@SessionAttribute Integer idUsuario, Model model) {
        var paciente = reservaService.obtenerPaciente(idUsuario);
        model.addAttribute("idPaciente", paciente.getIdPaciente());
        model.addAttribute("idioma", Locale.forLanguageTag("es-CR"));
        model.addAttribute("pasos", List.of("Fecha", "Horario", "Revisión", "Confirmación"));
    }

    @GetMapping
    public String consultarDisponibilidad(@RequestParam(required = false) Integer idPsicologo,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate fecha,
            Model model, RedirectAttributes atributos) {
        var hoy = LocalDate.now(ZONA);
        var inicio = fecha == null || fecha.isBefore(hoy) ? hoy : fecha;
        var profesionales = psicologoService.getPsicologosActivos();
        var profesional = profesionales.stream()
                .filter(p -> idPsicologo == null || idPsicologo.equals(p.getIdPsicologo()))
                .findFirst().orElse(null);
        if (idPsicologo != null && profesional == null) {
            return profesionalInactivo(atributos);
        }
        if (profesional != null) {
            model.addAttribute("dias", reservaService.consultarPeriodo(profesional.getIdPsicologo(), inicio));
        }
        model.addAttribute("paso", 1);
        model.addAttribute("psicologos", profesionales);
        model.addAttribute("profesional", profesional);
        model.addAttribute("fecha", inicio);
        model.addAttribute("hoy", hoy);
        model.addAttribute("anterior", inicio.minusDays(8).isBefore(hoy) ? hoy : inicio.minusDays(8));
        model.addAttribute("siguiente", inicio.plusDays(8));
        return VISTA;
    }

    @GetMapping("/horarios")
    public String horarios(@RequestParam Integer idPsicologo,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.TIME) LocalTime hora,
            @RequestParam(required = false) String modalidad,
            Model model, RedirectAttributes atributos) {
        var profesional = psicologoService.getPsicologoActivo(idPsicologo);
        if (profesional.isEmpty()) {
            return profesionalInactivo(atributos);
        }
        var horas = reservaService.consultarHoras(idPsicologo, fecha);
        model.addAttribute("paso", 2);
        model.addAttribute("profesional", profesional.get());
        model.addAttribute("fecha", fecha);
        model.addAttribute("horas", horas);
        model.addAttribute("hora", hora);
        model.addAttribute("modalidad", modalidad);
        return VISTA;
    }

    @GetMapping("/resumen")
    public String resumen(@RequestParam Integer idPsicologo,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(iso = ISO.TIME) LocalTime hora,
            @RequestParam String modalidad, HttpSession sesion, Model model,
            RedirectAttributes atributos) {
        var profesional = psicologoService.getPsicologoActivo(idPsicologo);
        if (profesional.isEmpty()) {
            return profesionalInactivo(atributos);
        }
        if (!reservaService.consultarHoras(idPsicologo, fecha).contains(hora)) {
            return volverAHorarios(atributos, idPsicologo, fecha, modalidad,
                    "Ese horario ya no está disponible. Elige otra hora o cambia la fecha.");
        }
        if (!"VIRTUAL".equals(modalidad) && !"PRESENCIAL".equals(modalidad)) {
            return volverAHorarios(atributos, idPsicologo, fecha, modalidad, "Elige una modalidad válida.");
        }
        synchronized (sesion) {
            if (sesion.getAttribute("tokenReserva") == null) {
                sesion.setAttribute("tokenReserva", UUID.randomUUID().toString());
            }
            model.addAttribute("tokenReserva", sesion.getAttribute("tokenReserva"));
        }
        model.addAttribute("paso", 3);
        model.addAttribute("profesional", profesional.get());
        model.addAttribute("fecha", fecha);
        model.addAttribute("hora", hora);
        model.addAttribute("modalidad", modalidad);
        return VISTA;
    }

    @PostMapping("/confirmar")
    public String confirmarReserva(@SessionAttribute Integer idUsuario,
            @RequestParam Integer idPsicologo,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(iso = ISO.TIME) LocalTime hora,
            @RequestParam String modalidad,
            @RequestParam(required = false) String tokenReserva,
            HttpSession sesion, RedirectAttributes atributos) {
        synchronized (sesion) {
            if (tokenReserva == null || !tokenReserva.equals(sesion.getAttribute("tokenReserva"))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solicitud no autorizada");
            }
            sesion.removeAttribute("tokenReserva");
        }
        try {
            var cita = reservaService.reservar(idUsuario, idPsicologo, fecha, hora, modalidad);
            atributos.addFlashAttribute("idReserva", cita.getIdCita());
            return "redirect:/paciente/reservar/resultado";
        } catch (IllegalArgumentException e) {
            return volverAHorarios(atributos, idPsicologo, fecha, modalidad, e.getMessage());
        }
    }

    @GetMapping("/resultado")
    public String resultado(Model model, RedirectAttributes atributos) {
        if (!(model.getAttribute("idReserva") instanceof Integer idReserva)) {
            return "redirect:/paciente/citas";
        }
        var cita = reservaService.getCitaPaciente(idReserva, (Integer) model.getAttribute("idPaciente"));
        model.addAttribute("paso", 4);
        model.addAttribute("profesional", cita.getPsicologo());
        model.addAttribute("fecha", cita.getFecha());
        model.addAttribute("hora", cita.getHora());
        model.addAttribute("modalidad", cita.getModalidad());
        return VISTA;
    }

    private String profesionalInactivo(RedirectAttributes atributos) {
        atributos.addFlashAttribute("error", "El profesional solicitado no está disponible.");
        return "redirect:/paciente/psicologos";
    }

    private String volverAHorarios(RedirectAttributes atributos, Integer idPsicologo,
            LocalDate fecha, String modalidad, String error) {
        atributos.addFlashAttribute("error", error);
        atributos.addAttribute("idPsicologo", idPsicologo);
        atributos.addAttribute("fecha", fecha.toString());
        atributos.addAttribute("modalidad", modalidad);
        return "redirect:/paciente/reservar/horarios";
    }
}
