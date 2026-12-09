
package com.psicocitas.controller;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.paciente;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class historialController {

    private final citaRepository citaRepository;
    private final pacienteRepository pacienteRepository;
    private final psicologoRepository psicologoRepository;

    private static final Set<String> ESTADOS_ACTIVOS = Set.of(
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

        paciente pacienteActual = pacienteRepository
                .findByUsuario_IdUsuario(idUsuario)
                .filter(p -> p.isActivo())
                .filter(p -> p.getUsuario() != null)
                .filter(p -> p.getUsuario().isActivo())
                .filter(p -> "PACIENTE".equals(
                        p.getUsuario().getRol()))
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Acceso exclusivo para pacientes"));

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

            boolean futura = fechaHora.isAfter(ahora);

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
}
