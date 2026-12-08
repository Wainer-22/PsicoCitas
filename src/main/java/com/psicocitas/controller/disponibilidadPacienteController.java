package com.psicocitas.controller;

import com.psicocitas.domain.horario;
import com.psicocitas.domain.psicologo;
import com.psicocitas.domain.cita;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.service.horarioService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class disponibilidadPacienteController {

    private final horarioService horarioService;
    private final psicologoRepository psicologoRepository;
    private final citaRepository citaRepository;

    @GetMapping("/paciente/reservar")
    public String consultarDisponibilidad(
            @RequestParam(required = false) Integer idPsicologo,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Model model) {

        ZoneId zona = ZoneId.of("America/Costa_Rica");
        LocalDateTime ahora = LocalDateTime.now(zona);

        if (fecha == null) {
            fecha = ahora.toLocalDate();
        }

        final LocalDate fechaSeleccionada = fecha;

        List<psicologo> profesionales
                = psicologoRepository.findByActivoTrue()
                        .stream()
                        .filter(p -> p.getUsuario().isActivo())
                        .toList();

        final Integer idSeleccionado = idPsicologo;

        psicologo seleccionado = profesionales.stream()
                .filter(p -> p.getIdPsicologo()
                        .equals(idSeleccionado))
                .findFirst()
                .orElse(profesionales.isEmpty()
                        ? null : profesionales.get(0));

        Set<LocalTime> horasDisponibles = new TreeSet<>();

        if (seleccionado != null
                && !fecha.isBefore(ahora.toLocalDate())) {

            List<horario> horarios
                    = horarioService.getHorarios(
                            seleccionado.getIdPsicologo());

            List<cita> citasReservadas
                    = citaRepository.findByIdPsicologoAndFecha(
                            seleccionado.getIdPsicologo(), fecha);

            String diaSemana = fecha.getDayOfWeek()
                    .getDisplayName(
                            TextStyle.FULL,
                            Locale.forLanguageTag("es-CR"));

            for (horario h : horarios) {

                if (!h.isActivo()
                        || !diaSemana.equalsIgnoreCase(h.getDiaSemana())
                        || h.getHoraInicio() == null
                        || h.getHoraFin() == null) {
                    continue;
                }

                int duracion = h.getDuracionSesion() == null
                        ? 50 : h.getDuracionSesion();

                if (duracion <= 0 || duracion > 1440) {
                    continue;
                }

                LocalDateTime inicio
                        = fecha.atTime(h.getHoraInicio());

                LocalDateTime fin
                        = fecha.atTime(h.getHoraFin());

                while (!inicio.plusMinutes(duracion).isAfter(fin)) {

                    LocalDateTime inicioSesion = inicio;
                    LocalDateTime finSesion
                            = inicio.plusMinutes(duracion);

                    boolean ocupado = citasReservadas.stream()
                            .filter(c -> !"CANCELADA"
                                    .equalsIgnoreCase(c.getEstado()))
                            .anyMatch(c -> {

                                LocalDateTime inicioCita
                                        = fechaSeleccionada.atTime(c.getHora());

                                LocalDateTime finCita
                                        = inicioCita.plusMinutes(duracion);

                                return inicioSesion.isBefore(finCita)
                                        && inicioCita.isBefore(finSesion);
                            });

                    if (!ocupado && inicio.isAfter(ahora)) {
                        horasDisponibles.add(inicio.toLocalTime());
                    }

                    inicio = inicio.plusMinutes(duracion + 10L);
                }
            }
        }

        DateTimeFormatter formato
                = DateTimeFormatter.ofPattern("HH:mm");

        List<String> horas = horasDisponibles.stream()
                .map(h -> h.format(formato))
                .toList();

        String nombrePsicologo = seleccionado == null
                ? "Sin profesionales disponibles"
                : seleccionado.getUsuario().getNombre()
                + " "
                + seleccionado.getUsuario().getApellidos();

        model.addAttribute("psicologos", profesionales);
        model.addAttribute("idPsicologo",
                seleccionado == null
                        ? null : seleccionado.getIdPsicologo());

        model.addAttribute("nombrePsicologo", nombrePsicologo);
        model.addAttribute("fecha", fecha);
        model.addAttribute("fechaMinima", ahora.toLocalDate());
        model.addAttribute("horas", horas);

        return "paciente/reservar";
    }
}
