package com.psicocitas.controller;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.bloqueoFechaRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
public class agendaController {

    private final bloqueoFechaRepository bloqueos;
    private final citaRepository citaRepository;
    private final pacienteRepository pacienteRepository;
    private final psicologoRepository psicologoRepository;

    @GetMapping("/psicologo/agenda")
    public String agenda(
            @RequestParam(defaultValue = "semana") String vista,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,
            HttpSession sesion,
            Model model) {

        // Identificar al usuario autenticado.
        Object idSesion = sesion.getAttribute("idUsuario");

        if (!(idSesion instanceof Integer idUsuario)) {
            return "redirect:/acceso/login";
        }

        // Obtener el perfil real del psicologo.
        psicologo profesional = psicologoRepository
                .findByUsuario_IdUsuario(idUsuario)
                .filter(p -> p.isActivo())
                .filter(p -> p.getUsuario().isActivo())
                .filter(p -> "PSICOLOGO".equals(
                        p.getUsuario().getRol()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Perfil de psicologo no disponible"));

        Integer idPsicologo = profesional.getIdPsicologo();

        String nombrePsicologo =
                profesional.getUsuario().getNombre()
                + " "
                + profesional.getUsuario().getApellidos();

        String iniciales =
                profesional.getUsuario().getNombre()
                        .substring(0, 1)
                + profesional.getUsuario().getApellidos()
                        .substring(0, 1);

        iniciales = iniciales.toUpperCase(Locale.ROOT);

        // Fecha actual de Costa Rica.
        if (fecha == null) {
            fecha = LocalDate.now(
                    ZoneId.of("America/Costa_Rica"));
        }

        // Validar el tipo de vista.
        if (!vista.equals("dia")
                && !vista.equals("semana")
                && !vista.equals("mes")) {

            vista = "semana";
        }

        LocalDate inicio;
        LocalDate fin;
        LocalDate anterior;
        LocalDate siguiente;

        switch (vista) {

            case "dia" -> {
                inicio = fecha;
                fin = fecha;
                anterior = fecha.minusDays(1);
                siguiente = fecha.plusDays(1);
            }

            case "mes" -> {
                YearMonth mes = YearMonth.from(fecha);
                inicio = mes.atDay(1);
                fin = mes.atEndOfMonth();
                anterior = fecha.minusMonths(1);
                siguiente = fecha.plusMonths(1);
            }

            default -> {
                inicio = fecha.with(DayOfWeek.MONDAY);
                fin = inicio.plusDays(6);
                anterior = fecha.minusWeeks(1);
                siguiente = fecha.plusWeeks(1);
            }
        }

        // Consultar exclusivamente las citas
        // del psicologo autenticado.
        List<cita> citas = citaRepository
                .findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(
                        idPsicologo, inicio, fin);

        List<LocalDate> dias = new ArrayList<>();

        Map<LocalDate, List<cita>> citasPorDia =
                new HashMap<>();

        LocalDate dia = inicio;

        while (!dia.isAfter(fin)) {

            dias.add(dia);
            citasPorDia.put(dia, new ArrayList<>());
            dia = dia.plusDays(1);
        }

        for (cita c : citas) {
            citasPorDia.get(c.getFecha()).add(c);
        }

        // Obtener nombres reales de los pacientes.
        Map<Integer, String> nombresPacientes =
                new HashMap<>();

        for (cita c : citas) {

            if (!nombresPacientes.containsKey(
                    c.getIdPaciente())) {

                String nombre = pacienteRepository
                        .findById(c.getIdPaciente())
                        .map(p -> p.getNombre()
                                + " "
                                + p.getApellidos())
                        .orElse("Paciente no disponible");

                nombresPacientes.put(
                        c.getIdPaciente(), nombre);
            }
        }

        DateTimeFormatter formato =
                DateTimeFormatter.ofPattern(
                        "d MMMM yyyy",
                        Locale.forLanguageTag("es-CR"));

        // Informacion del profesional.
        model.addAttribute("idPsicologo", idPsicologo);
        model.addAttribute("nombrePsicologo", nombrePsicologo);
        model.addAttribute("inicialesPsicologo", iniciales);

        model.addAttribute("especialidadPsicologo",
                profesional.getEspecialidad().getNombre());

        // Informacion de la agenda.
        model.addAttribute("vista", vista);
        model.addAttribute("fecha", fecha);
        model.addAttribute("inicio", inicio);
        model.addAttribute("fin", fin);
        model.addAttribute("anterior", anterior);
        model.addAttribute("siguiente", siguiente);
        model.addAttribute("dias", dias);
        var periodos = bloqueos.enPeriodo(idPsicologo, inicio, fin);
        Map<LocalDate, String> ausencias = new HashMap<>();
        for (LocalDate fechaAgenda : dias) {
            periodos.stream().filter(b -> b.incluye(fechaAgenda)).findFirst()
                    .ifPresent(b -> ausencias.put(fechaAgenda, b.getMotivo()));
        }
        model.addAttribute("ausencias", ausencias);
        model.addAttribute("citas", citas);
        model.addAttribute("citasPorDia", citasPorDia);
        model.addAttribute("nombresPacientes", nombresPacientes);

        model.addAttribute("tituloPeriodo",
                inicio.format(formato)
                + (inicio.equals(fin) ? ""
                : " - " + fin.format(formato)));

        return "psicologo/agenda";
    }
}