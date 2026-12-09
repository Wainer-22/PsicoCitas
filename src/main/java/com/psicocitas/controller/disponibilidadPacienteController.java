
package com.psicocitas.controller;

import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.reservaService;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class disponibilidadPacienteController {

    private final reservaService reservaService;
    private final psicologoRepository psicologoRepository;

    private static final ZoneId ZONA =
            ZoneId.of("America/Costa_Rica");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ISO_LOCAL_DATE;

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    @GetMapping("/paciente/reservar")
    public String consultarDisponibilidad(

            @RequestParam(required = false)
            Integer idPsicologo,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,

            Model model,
            HttpSession session) {

        Integer idUsuario =
                (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {
            return "redirect:/login";
        }

        reservaService.obtenerPaciente(idUsuario);

        LocalDate hoy = LocalDate.now(ZONA);

        if (fecha == null) {
            fecha = hoy;
        }

        List<psicologo> profesionales =
                psicologoRepository.findByActivoTrue()
                        .stream()
                        .filter(p -> p.getUsuario() != null)
                        .filter(p -> p.getUsuario().isActivo())
                        .filter(p -> "PSICOLOGO".equals(
                                p.getUsuario().getRol()))
                        .toList();

        final Integer idSeleccionado = idPsicologo;

        psicologo seleccionado = profesionales.stream()
                .filter(p -> p.getIdPsicologo()
                        .equals(idSeleccionado))
                .findFirst()
                .orElse(profesionales.isEmpty()
                        ? null : profesionales.get(0));

        List<String> horas = List.of();

        if (seleccionado != null
                && !fecha.isBefore(hoy)) {

            horas = reservaService.consultarHoras(
                            seleccionado.getIdPsicologo(),
                            fecha)
                    .stream()
                    .map(h -> h.format(FORMATO_HORA))
                    .toList();
        }

        String nombrePsicologo = seleccionado == null
                ? "Sin profesionales disponibles"
                : seleccionado.getUsuario().getNombre()
                + " "
                + seleccionado.getUsuario().getApellidos();

        String tokenReserva;

        synchronized (session) {

            tokenReserva = (String)
                    session.getAttribute("tokenReserva");

            if (tokenReserva == null) {

                tokenReserva = UUID.randomUUID().toString();

                session.setAttribute(
                        "tokenReserva",
                        tokenReserva);
            }
        }

        model.addAttribute("tokenReserva", tokenReserva);
        model.addAttribute("psicologos", profesionales);

        model.addAttribute(
                "idPsicologo",
                seleccionado == null
                        ? null : seleccionado.getIdPsicologo());

        model.addAttribute(
                "nombrePsicologo", nombrePsicologo);

        model.addAttribute("fecha", fecha);
        model.addAttribute("fechaMinima", hoy);
        model.addAttribute("horas", horas);

        return "paciente/reservar";
    }

    @PostMapping("/paciente/reservar/confirmar")
    public String confirmarReserva(

            @RequestParam Integer idPsicologo,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime hora,

            @RequestParam String modalidad,

            @RequestParam(required = false)
            String tokenReserva,

            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer idUsuario =
                (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {
            return "redirect:/login";
        }

        String tokenSesion = (String)
                session.getAttribute("tokenReserva");

        if (tokenSesion == null
                || !tokenSesion.equals(tokenReserva)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solicitud no autorizada");
        }

        try {

            reservaService.reservar(
                    idUsuario,
                    idPsicologo,
                    fecha,
                    hora,
                    modalidad);

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Tu cita fue reservada correctamente");

            return "redirect:/paciente/citas";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage());

            redirectAttributes.addAttribute(
                    "idPsicologo",
                    idPsicologo);

            redirectAttributes.addAttribute(
                    "fecha",
                    fecha.format(FORMATO_FECHA));

            return "redirect:/paciente/reservar";
        }
    }
}
