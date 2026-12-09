
package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.horario;
import com.psicocitas.domain.paciente;
import com.psicocitas.domain.psicologo;

import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.horarioRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.TextStyle;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class reservaService {

    private final citaRepository citaRepository;
    private final pacienteRepository pacienteRepository;
    private final psicologoRepository psicologoRepository;
    private final horarioRepository horarioRepository;

    private static final ZoneId ZONA =
            ZoneId.of("America/Costa_Rica");

    private static final Set<String> MODALIDADES =
            Set.of("VIRTUAL", "PRESENCIAL");

    private static final Set<Integer> DURACIONES =
            Set.of(30, 45, 50, 60);

    @Transactional(readOnly = true)
    public paciente obtenerPaciente(Integer idUsuario) {

        if (idUsuario == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesion");
        }

        return pacienteRepository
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
    }

    @Transactional(readOnly = true)
    public Set<LocalTime> consultarHoras(
            Integer idPsicologo,
            LocalDate fecha) {

        return calcularHoras(idPsicologo, fecha);
    }

    private Set<LocalTime> calcularHoras(
            Integer idPsicologo,
            LocalDate fecha) {

        Set<LocalTime> disponibles = new TreeSet<>();

        LocalDateTime ahora =
                LocalDateTime.now(ZONA);

        if (fecha == null
                || fecha.isBefore(ahora.toLocalDate())) {

            return disponibles;
        }

        List<horario> horarios = horarioRepository
                .findByIdPsicologoOrderByIdHorarioAsc(
                        idPsicologo);

        List<cita> reservadas = citaRepository
                .findByIdPsicologoAndFecha(
                        idPsicologo, fecha);

        String dia = fecha.getDayOfWeek()
                .getDisplayName(
                        TextStyle.FULL,
                        Locale.forLanguageTag("es-CR"));

        for (horario h : horarios) {

            if (!h.isActivo()
                    || !dia.equalsIgnoreCase(h.getDiaSemana())
                    || h.getHoraInicio() == null
                    || h.getHoraFin() == null
                    || h.getDuracionSesion() == null
                    || !DURACIONES.contains(
                            h.getDuracionSesion())) {

                continue;
            }

            int duracion = h.getDuracionSesion();

            LocalDateTime inicio =
                    fecha.atTime(h.getHoraInicio());

            LocalDateTime fin =
                    fecha.atTime(h.getHoraFin());

            while (!inicio.plusMinutes(duracion)
                    .isAfter(fin)) {

                LocalDateTime inicioSesion = inicio;

                LocalDateTime finSesion =
                        inicioSesion.plusMinutes(duracion);

                boolean ocupado = reservadas.stream()
                        .filter(c -> !"CANCELADA"
                                .equalsIgnoreCase(c.getEstado()))
                        .anyMatch(c -> {

                            LocalDateTime inicioCita =
                                    fecha.atTime(c.getHora());

                            LocalDateTime finCita =
                                    inicioCita.plusMinutes(
                                            duracion);

                            return inicioSesion.isBefore(
                                            finCita.plusMinutes(10))
                                    && inicioCita.isBefore(
                                            finSesion.plusMinutes(10));
                        });

                if (!ocupado && inicio.isAfter(ahora)) {

                    disponibles.add(
                            inicio.toLocalTime());
                }

                inicio = inicio.plusMinutes(
                        duracion + 10L);
            }
        }

        return disponibles;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public cita reservar(
            Integer idUsuario,
            Integer idPsicologo,
            LocalDate fecha,
            LocalTime hora,
            String modalidad) {

        paciente pacienteActual =
                obtenerPaciente(idUsuario);

        if (idPsicologo == null
                || fecha == null
                || hora == null
                || modalidad == null) {

            throw new IllegalArgumentException(
                    "Completa todos los datos de la cita");
        }

        modalidad = modalidad.trim()
                .toUpperCase(Locale.ROOT);

        if (!MODALIDADES.contains(modalidad)) {

            throw new IllegalArgumentException(
                    "La modalidad seleccionada no es valida");
        }

        if (!fecha.atTime(hora).isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    "No puedes reservar una cita en el pasado");
        }

        // Bloquear al profesional durante la reservacion.
        psicologo profesional = psicologoRepository
                .buscarConBloqueo(idPsicologo)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El profesional no existe"));

        if (!profesional.isActivo()
                || profesional.getUsuario() == null
                || !profesional.getUsuario().isActivo()
                || !"PSICOLOGO".equals(
                        profesional.getUsuario().getRol())) {

            throw new IllegalArgumentException(
                    "El profesional no esta disponible");
        }

        // Consultar nuevamente dentro de la transaccion.
        Set<LocalTime> disponibles =
                calcularHoras(idPsicologo, fecha);

        if (!disponibles.contains(hora)) {

            throw new IllegalArgumentException(
                    "El horario seleccionado ya no esta disponible");
        }

        // Crear la nueva cita.
        cita nueva = new cita();

        nueva.setIdPaciente(
                pacienteActual.getIdPaciente());

        nueva.setIdPsicologo(idPsicologo);
        nueva.setFecha(fecha);
        nueva.setHora(hora);
        nueva.setModalidad(modalidad);
        nueva.setEstado("PROGRAMADA");

        return citaRepository.saveAndFlush(nueva);
    }
}
