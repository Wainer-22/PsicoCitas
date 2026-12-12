
package com.psicocitas.controller;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.paciente;

import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.reservaService;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.time.ZoneId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class historialController {

    private final citaRepository citaRepository;
    private final psicologoRepository psicologoRepository;
    private final reservaService reservaService;

    private static final Set<String> ESTADOS_ACTIVOS =
            Set.of(
                    "PROGRAMADA",
                    "CONFIRMADA",
                    "REPROGRAMADA"
            );

    @GetMapping("/paciente/citas")
    public String misCitas(
            Model model,
            HttpSession session) {

        Integer idUsuario =
                (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {

            return "redirect:/login";
        }

        paciente pacienteActual =
                reservaService.obtenerPaciente(idUsuario);

        List<cita> todas = citaRepository
                .findByIdPacienteOrderByFechaDescHoraDesc(
                        pacienteActual.getIdPaciente());

        List<cita> proximas = new ArrayList<>();
        List<cita> historial = new ArrayList<>();

        LocalDateTime ahora = LocalDateTime.now(
                ZoneId.of("America/Costa_Rica"));

        for (cita c : todas) {

            LocalDateTime fechaHora =
                    c.getFecha().atTime(c.getHora());

            boolean futura =
                    fechaHora.isAfter(ahora);

            boolean activa =
                    ESTADOS_ACTIVOS.contains(c.getEstado());

            if (futura && activa) {

                proximas.add(c);

            } else {

                historial.add(c);
            }
        }

        proximas.sort(
                Comparator.comparing(cita::getFecha)
                        .thenComparing(cita::getHora)
        );

        Map<Integer, String> nombresPsicologos =
                new HashMap<>();

        for (cita c : todas) {

            nombresPsicologos.computeIfAbsent(
                    c.getIdPsicologo(),
                    id -> psicologoRepository.findById(id)
                            .map(p -> p.getUsuario().getNombre()
                                    + " "
                                    + p.getUsuario().getApellidos())
                            .orElse("Profesional no disponible")
            );
        }

        // Generar un token de seguridad para cancelar.
        String tokenCancelar;

        synchronized (session) {

            tokenCancelar = (String)
                    session.getAttribute("tokenCancelar");

            if (tokenCancelar == null) {

                tokenCancelar =
                        UUID.randomUUID().toString();

                session.setAttribute(
                        "tokenCancelar",
                        tokenCancelar);
            }
        }

        model.addAttribute("tokenCancelar", tokenCancelar);
        model.addAttribute("proximas", proximas);
        model.addAttribute("historial", historial);

        model.addAttribute(
                "cantidadProximas", proximas.size());

        model.addAttribute(
                "cantidadHistorial", historial.size());

        model.addAttribute(
                "nombresPsicologos", nombresPsicologos);

        model.addAttribute(
                "pacienteActual", pacienteActual);

        return "paciente/misCitas";
    }

    @PostMapping("/paciente/citas/cancelar")
    public String cancelarCita(

            @RequestParam Integer idCita,

            @RequestParam(required = false)
            String tokenCancelar,

            HttpSession session,

            RedirectAttributes redirectAttributes) {

        Integer idUsuario =
                (Integer) session.getAttribute("idUsuario");

        if (idUsuario == null) {

            return "redirect:/login";
        }

        String tokenSesion = (String)
                session.getAttribute("tokenCancelar");

        if (tokenSesion == null
                || !tokenSesion.equals(tokenCancelar)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solicitud no autorizada");
        }

        try {

            reservaService.cancelar(
                    idUsuario,
                    idCita);

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Tu cita fue cancelada correctamente");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage());
        }

        return "redirect:/paciente/citas";
    }
}
