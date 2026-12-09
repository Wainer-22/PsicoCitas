
package com.psicocitas.controller;

import com.psicocitas.domain.cita;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.reprogramacionService;
import com.psicocitas.service.reservaService;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class reprogramacionController {

    private final reprogramacionService reprogramacionService;
    private final reservaService reservaService;
    private final psicologoRepository psicologoRepository;

    private static final ZoneId ZONA =
            ZoneId.of("America/Costa_Rica");

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    @GetMapping("/paciente/citas/reprogramar")
    public String mostrarFormulario(

            @RequestParam Integer idCita,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,

            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Integer idUsuario =
                (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {

            return "redirect:/login";
        }

        cita citaActual;

        try {

            citaActual = reprogramacionService.obtenerCita(
                    idUsuario,
                    idCita);

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());

            return "redirect:/paciente/citas";
        }

        LocalDate hoy = LocalDate.now(ZONA);

        if (fecha == null) {

            fecha = citaActual.getFecha();
        }

        String nombrePsicologo = psicologoRepository
                .findById(citaActual.getIdPsicologo())
                .map(p -> p.getUsuario().getNombre()
                        + " "
                        + p.getUsuario().getApellidos())
                .orElse("Profesional no disponible");

        List<String> horas = reservaService
                .consultarHoras(
                        citaActual.getIdPsicologo(),
                        fecha)
                .stream()
                .map(h -> h.format(FORMATO_HORA))
                .toList();

        String tokenReprogramar;

        synchronized (session) {

            tokenReprogramar = (String)
                    session.getAttribute("tokenReprogramar");

            if (tokenReprogramar == null) {

                tokenReprogramar =
                        UUID.randomUUID().toString();

                session.setAttribute(
                        "tokenReprogramar",
                        tokenReprogramar);
            }
        }

        model.addAttribute("citaActual", citaActual);
        model.addAttribute("nombrePsicologo", nombrePsicologo);
        model.addAttribute("fecha", fecha);
        model.addAttribute("fechaMinima", hoy);
        model.addAttribute("horas", horas);
        model.addAttribute("tokenReprogramar", tokenReprogramar);

        return "paciente/reprogramar";
    }

    @PostMapping("/paciente/citas/reprogramar/confirmar")
    public String confirmarReprogramacion(

            @RequestParam Integer idCita,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime hora,

            @RequestParam(required = false)
            String tokenReprogramar,

            HttpSession session,

            RedirectAttributes redirectAttributes) {

        Integer idUsuario =
                (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {

            return "redirect:/login";
        }

        String tokenSesion = (String)
                session.getAttribute("tokenReprogramar");

        if (tokenSesion == null
                || !tokenSesion.equals(tokenReprogramar)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solicitud no autorizada");
        }

        try {

            reprogramacionService.reprogramar(
                    idUsuario,
                    idCita,
                    fecha,
                    hora);

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Tu cita fue reprogramada correctamente");

            return "redirect:/paciente/citas";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage());

            redirectAttributes.addAttribute(
                    "idCita",
                    idCita);

            redirectAttributes.addAttribute(
                    "fecha",
                    fecha.format(
                            DateTimeFormatter.ISO_LOCAL_DATE));

            return "redirect:/paciente/citas/reprogramar";
        }
    }
}
