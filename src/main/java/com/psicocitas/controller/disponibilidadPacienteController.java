package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.service.psicologoService;
import com.psicocitas.service.reservaService;
import static com.psicocitas.service.reservaService.DIAS_PERIODO;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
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

    private final Mensajes textos;

    private final reservaService reservaService;
    private final psicologoService psicologoService;

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final String VISTA = "paciente/reservar";

    private record Revision(Integer profesional, LocalDate fecha, LocalTime hora,
            String modalidad, int duracion) {}

    @ModelAttribute
    public void preparar(@SessionAttribute Integer idUsuario, Model model) {
        var paciente = reservaService.obtenerPaciente(idUsuario);
        model.addAttribute("idPaciente", paciente.getIdPaciente());
        model.addAttribute("pasos", List.of(textos.get("general.fecha"), textos.get("mensaje.horario"), textos.get("mensaje.revision"), textos.get("mensaje.confirmacion")));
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
        var anterior = inicio.minusDays(DIAS_PERIODO);
        model.addAttribute("anterior", anterior.isBefore(hoy) ? hoy : anterior);
        model.addAttribute("siguiente", inicio.plusDays(DIAS_PERIODO));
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
        var duracion = reservaService.consultarTurnos(idPsicologo, fecha).get(hora);
        if (duracion == null) {
            return volverAHorarios(atributos, idPsicologo, fecha, modalidad,
                    textos.get("mensaje.eseHorarioYaNoEstaDisponible"));
        }
        if (!"VIRTUAL".equals(modalidad) && !"PRESENCIAL".equals(modalidad)) {
            return volverAHorarios(atributos, idPsicologo, fecha, modalidad, textos.get("mensaje.eligeUnaModalidadValida"));
        }
        var revision = new Revision(idPsicologo, fecha, hora, modalidad, duracion);
        synchronized (sesion) {
            if (!revision.equals(sesion.getAttribute("revisionReserva"))) {
                sesion.setAttribute("revisionReserva", revision);
                sesion.setAttribute("tokenReserva", UUID.randomUUID().toString());
            }
            model.addAttribute("tokenReserva", sesion.getAttribute("tokenReserva"));
        }
        model.addAttribute("paso", 3);
        model.addAttribute("duracion", duracion);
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
        int duracion;
        synchronized (sesion) {
            if (tokenReserva == null || !tokenReserva.equals(sesion.getAttribute("tokenReserva"))
                    || !(sesion.getAttribute("revisionReserva") instanceof Revision revision)
                    || !revision.equals(new Revision(idPsicologo, fecha, hora, modalidad, revision.duracion()))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, textos.get("mensaje.solicitudNoAutorizada"));
            }
            duracion = revision.duracion();
            sesion.removeAttribute("revisionReserva");
            sesion.removeAttribute("tokenReserva");
        }
        try {
            var cita = reservaService.reservar(idUsuario, idPsicologo, fecha, hora, modalidad, duracion);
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
        model.addAttribute("duracion", cita.getDuracionSesion());
        model.addAttribute("profesional", cita.getPsicologo());
        model.addAttribute("fecha", cita.getFecha());
        model.addAttribute("hora", cita.getHora());
        model.addAttribute("modalidad", cita.getModalidad());
        return VISTA;
    }

    private String profesionalInactivo(RedirectAttributes atributos) {
        atributos.addFlashAttribute("error", textos.get("mensaje.elProfesionalSolicitadoNoEstaDisponible"));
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
