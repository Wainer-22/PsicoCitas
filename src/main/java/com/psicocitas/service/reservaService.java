
package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.horario;
import com.psicocitas.domain.paciente;
import com.psicocitas.domain.psicologo;

import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.bloqueoFechaRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.horarioRepository;

import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.TextStyle;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.TreeMap;
import java.util.Objects;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class reservaService {

    private final Mensajes textos;

    public static final int DIAS_PERIODO = 14;

    private final bloqueoFechaRepository bloqueos;
    private final citaRepository citaRepository;
    private final pacienteRepository pacienteRepository;
    private final psicologoRepository psicologoRepository;
    private final horarioRepository horarioRepository;
    private final transaccionCitaService transaccionCitaService;
    private final EntityManager entityManager;
    private final recordatorioService recordatorioService;

    private static final ZoneId ZONA =
            ZoneId.of("America/Costa_Rica");

    public static final List<String> MOTIVOS = List.of(
            "No podré asistir", "Motivos laborales", "Motivos de salud", "Otro");

    private static final Set<String> MODALIDADES =
            Set.of("VIRTUAL", "PRESENCIAL");

    private static final Set<Integer> DURACIONES =
            Set.of(30, 45, 50, 60);

    private static final Set<String> ESTADOS_ACTIVOS =
            Set.of(
                    "PROGRAMADA",
                    "CONFIRMADA",
                    "REPROGRAMADA"
            );

    @Transactional(readOnly = true)
    public paciente obtenerPaciente(Integer idUsuario) {

        if (idUsuario == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    textos.get("mensaje.debesIniciarSesion"));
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
                                textos.get("mensaje.accesoExclusivoParaPacientes")));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public paciente bloquearPaciente(Integer idUsuario) {

        paciente actual = obtenerPaciente(idUsuario);

        paciente bloqueado = pacienteRepository
                .buscarConBloqueo(actual.getIdPaciente())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                textos.get("mensaje.pacienteNoDisponible")));

        entityManager.refresh(bloqueado);

        if (!bloqueado.isActivo()
                || bloqueado.getUsuario() == null
                || !bloqueado.getUsuario().isActivo()
                || !idUsuario.equals(
                        bloqueado.getUsuario().getIdUsuario())
                || !"PACIENTE".equals(
                        bloqueado.getUsuario().getRol())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    textos.get("mensaje.accesoExclusivoParaPacientes"));
        }

        return bloqueado;
    }

    @Transactional(readOnly = true)
    public Set<LocalTime> consultarHoras(
            Integer idPsicologo,
            LocalDate fecha) {

        return consultarTurnos(idPsicologo, fecha).keySet();
    }

    @Transactional(readOnly = true)
    public cita getCitaPaciente(Integer idCita, Integer idPaciente) {
        return citaRepository.findByIdCitaAndIdPaciente(idCita, idPaciente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public record DiaDisponible(LocalDate fecha, int cupos) {
    }

    @Transactional(readOnly = true)
    public List<DiaDisponible> consultarPeriodo(Integer idPsicologo, LocalDate inicio) {
        var siguiente = inicio.plusDays(DIAS_PERIODO);
        var fin = siguiente.minusDays(1);
        var horarios = horarioRepository.findByIdPsicologoOrderByIdHorarioAsc(idPsicologo);
        var citas = citaRepository.findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(
                idPsicologo, inicio, fin);
        var ahora = LocalDateTime.now(ZONA);
        var ausencias = bloqueos.enPeriodo(idPsicologo, inicio, fin);
        return inicio.datesUntil(siguiente)
                .map(fecha -> new DiaDisponible(fecha, ausencias.stream().anyMatch(b -> b.incluye(fecha))
                        ? 0 : turnos(fecha, horarios,
                        citas.stream().filter(c -> fecha.equals(c.getFecha())).toList(), ahora).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<LocalTime, Integer> consultarTurnos(Integer idPsicologo, LocalDate fecha) {
        var ahora = LocalDateTime.now(ZONA);
        if (fecha == null || fecha.isBefore(ahora.toLocalDate())
                || !bloqueos.enPeriodo(idPsicologo, fecha, fecha).isEmpty()) {
            return Map.of();
        }
        return turnos(fecha,
                horarioRepository.findByIdPsicologoOrderByIdHorarioAsc(idPsicologo),
                citaRepository.findByIdPsicologoAndFecha(idPsicologo, fecha), ahora);
    }

    Map<LocalTime, Integer> turnos(LocalDate fecha, List<horario> horarios,
            List<cita> reservadas, LocalDateTime ahora) {
        var disponibles = new TreeMap<LocalTime, Integer>();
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
                                    inicioCita.plusMinutes(c.getDuracionSesion() != null
                                            ? c.getDuracionSesion() : duracion);

                            return inicioSesion.isBefore(
                                            finCita.plusMinutes(10))
                                    && inicioCita.isBefore(
                                            finSesion.plusMinutes(10));
                        });

                if (!ocupado && inicio.isAfter(ahora)) {

                    disponibles.put(inicio.toLocalTime(), duracion);
                }

                inicio = inicio.plusMinutes(
                        duracion + 10L);
            }
        }

        return disponibles;
    }

    int duracionDe(cita actual) {
        return actual.getDuracionSesion() != null ? actual.getDuracionSesion()
                : obtenerDuracion(actual.getIdPsicologo(), actual.getFecha());
    }

    int obtenerDuracion(
            Integer idPsicologo,
            LocalDate fecha) {

        String dia = fecha.getDayOfWeek()
                .getDisplayName(
                        TextStyle.FULL,
                        Locale.forLanguageTag("es-CR"));

        return obtenerDuracion(horarioRepository.findByIdPsicologoOrderByIdHorarioAsc(idPsicologo), dia);
    }

    int obtenerDuracion(List<horario> horarios, String dia) {
        return horarios.stream()
                .filter(h -> dia.equalsIgnoreCase(
                        h.getDiaSemana()))
                .filter(h -> h.getDuracionSesion() != null)
                .filter(h -> DURACIONES.contains(
                        h.getDuracionSesion()))
                .map(h -> h.getDuracionSesion())
                .findFirst()
                .orElse(60);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    void validarSolapamientoPaciente(
            Integer idPaciente,
            int duracionNueva,
            LocalDate fecha,
            LocalTime hora,
            Integer idCitaExcluir) {

        LocalDateTime inicioNuevo =
                fecha.atTime(hora);

        LocalDateTime finNuevo =
                inicioNuevo.plusMinutes(duracionNueva);

        List<cita> existentes = citaRepository
                .findByIdPacienteAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(
                        idPaciente, fecha);

        for (cita existente : existentes) {

            if (!fecha.equals(existente.getFecha())
                    || !ESTADOS_ACTIVOS.contains(
                            existente.getEstado())
                    || Objects.equals(
                            existente.getIdCita(),
                            idCitaExcluir)) {

                continue;
            }

            int duracionExistente =
                    duracionDe(existente);

            LocalDateTime inicioExistente =
                    existente.getFecha()
                            .atTime(existente.getHora());

            LocalDateTime finExistente =
                    inicioExistente.plusMinutes(
                            duracionExistente);

            boolean solapamiento =
                    inicioNuevo.isBefore(finExistente)
                    && inicioExistente.isBefore(finNuevo);

            if (solapamiento) {

                throw new IllegalArgumentException(
                        textos.get("mensaje.yaTienesOtraCitaQueCoincide"));
            }
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public cita reservar(
            Integer idUsuario,
            Integer idPsicologo,
            LocalDate fecha,
            LocalTime hora,
            String modalidad) {

        return reservar(idUsuario, idPsicologo, fecha, hora, modalidad, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public cita reservar(Integer idUsuario, Integer idPsicologo, LocalDate fecha,
            LocalTime hora, String modalidad, Integer duracionRevisada) {
        paciente pacienteActual = bloquearPaciente(idUsuario);

        if (idPsicologo == null
                || fecha == null
                || hora == null
                || modalidad == null) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.completaTodosLosDatosDeLa"));
        }

        modalidad = modalidad.trim()
                .toUpperCase(Locale.ROOT);

        if (!MODALIDADES.contains(modalidad)) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.laModalidadSeleccionadaNoEsValida"));
        }

        if (!fecha.atTime(hora).isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.noPuedesReservarUnaCitaEn"));
        }

        psicologo profesional = psicologoRepository
                .buscarConBloqueo(idPsicologo)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                textos.get("mensaje.elProfesionalNoExiste")));

        if (!profesional.isActivo()
                || profesional.getUsuario() == null
                || !profesional.getUsuario().isActivo()
                || !"PSICOLOGO".equals(
                        profesional.getUsuario().getRol())) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.elProfesionalNoEstaDisponible"));
        }

        Integer duracion = consultarTurnos(idPsicologo, fecha).get(hora);
        if (duracion == null) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.elHorarioSeleccionadoYaNoEsta"));
        }

        if (duracionRevisada != null && !duracionRevisada.equals(duracion)) {
            throw new IllegalArgumentException(textos.get("mensaje.laDuracionDeLaSesionCambio"));
        }
        validarSolapamientoPaciente(
                pacienteActual.getIdPaciente(),
                duracion,
                fecha,
                hora,
                null);

        cita nueva = new cita();

        nueva.setPaciente(pacienteActual);
        nueva.setIdPaciente(
                pacienteActual.getIdPaciente());

        nueva.setIdPsicologo(idPsicologo);
        nueva.setFecha(fecha);
        nueva.setHora(hora);
        nueva.setDuracionSesion(duracion);
        nueva.setModalidad(modalidad);
        nueva.setEstado("PROGRAMADA");

        cita guardada =
                citaRepository.saveAndFlush(nueva);
        recordatorioService.programar(pacienteActual, guardada);

        transaccionCitaService.registrar(
                guardada.getIdCita(),
                idUsuario,
                "RESERVACION",
                null,
                null,
                guardada.getFecha(),
                guardada.getHora(),
                null,
                guardada.getEstado()
        );

        return guardada;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancelar(Integer idUsuario, Integer idCita, LocalDateTime original,
            String motivo, String comentario) {
        if (motivo == null || !MOTIVOS.contains(motivo)) {
            throw new IllegalArgumentException(textos.get("mensaje.seleccionaUnMotivoDeCancelacionValido"));
        }
        if (comentario != null && comentario.length() > 300) {
            throw new IllegalArgumentException(textos.get("mensaje.elComentarioNoPuedeSuperarLos"));
        }

        paciente pacienteActual =
                bloquearPaciente(idUsuario);

        cita citaActual = citaRepository
                .findByIdCitaAndIdPaciente(
                        idCita,
                        pacienteActual.getIdPaciente())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                textos.get("mensaje.laCitaNoExiste")));

        Integer idPsicologo =
                citaActual.getIdPsicologo();

        psicologoRepository
                .buscarConBloqueo(idPsicologo)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                textos.get("mensaje.elProfesionalNoExiste")));

        entityManager.refresh(citaActual);

        if (!pacienteActual.getIdPaciente()
                .equals(citaActual.getIdPaciente())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    textos.get("mensaje.laCitaNoExiste"));
        }

        if (!idPsicologo.equals(
                citaActual.getIdPsicologo())) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.laCitaHaCambiadoIntentaNuevamente"));
        }

        if (!ESTADOS_ACTIVOS.contains(
                citaActual.getEstado())) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.estaCitaNoSePuedeCancelar"));
        }

        LocalDateTime fechaHora =
                citaActual.getFecha()
                        .atTime(citaActual.getHora());

        if (!fechaHora.isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.noPuedesCancelarUnaCitaPasada"));
        }

        if (!fechaHora.equals(original)) {
            throw new IllegalArgumentException(textos.get("mensaje.elHorarioDeLaCitaCambio"));
        }
        registrarCancelacion(idUsuario, pacienteActual, citaActual, motivo, comentario);
    }

    // Ambos flujos ya han validado el horario y bloqueado al paciente y al profesional.
    void registrarCancelacion(Integer idUsuario, paciente pacienteActual, cita citaActual,
            String motivo, String comentario) {
        LocalDate fechaAnterior =
                citaActual.getFecha();

        LocalTime horaAnterior =
                citaActual.getHora();

        String estadoAnterior =
                citaActual.getEstado();

        citaActual.setMotivoCancelacion(motivo);
        citaActual.setComentarioCancelacion(
                comentario == null || comentario.isBlank() ? null : comentario.strip());
        citaActual.setEstado("CANCELADA");

        citaRepository.saveAndFlush(citaActual);
        recordatorioService.programar(pacienteActual, citaActual);

        transaccionCitaService.registrar(
                citaActual.getIdCita(),
                idUsuario,
                "CANCELACION",
                fechaAnterior,
                horaAnterior,
                null,
                null,
                estadoAnterior,
                "CANCELADA"
        );
    }
}
