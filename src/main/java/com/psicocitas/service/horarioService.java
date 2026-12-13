
package com.psicocitas.service;

import com.psicocitas.domain.horario;
import com.psicocitas.domain.cita;

import com.psicocitas.repository.horarioRepository;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.psicologoRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.Duration;
import java.time.format.TextStyle;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

@Service
@RequiredArgsConstructor
public class horarioService {

    private final horarioRepository horarioRepository;
    private final citaRepository citaRepository;
    private final psicologoRepository psicologoRepository;

    private static final List<String> DIAS = List.of(
            "Lunes",
            "Martes",
            "Mi\u00e9rcoles",
            "Jueves",
            "Viernes",
            "S\u00e1bado",
            "Domingo"
    );

    private static final Set<Integer> DURACIONES =
            Set.of(30, 45, 50, 60);

    @Transactional(readOnly = true)
    public List<horario> getHorarios(Integer idPsicologo) {

        return horarioRepository
                .findByIdPsicologoOrderByIdHorarioAsc(
                        idPsicologo);
    }

    @Transactional(readOnly = true)
    public List<horario> getHorariosActivos(Integer idPsicologo) {
        var horarios = getHorarios(idPsicologo);
        return DIAS.stream()
                .flatMap(dia -> horarios.stream().filter(h -> dia.equalsIgnoreCase(h.getDiaSemana())))
                .filter(h -> h.isActivo() && h.getHoraInicio() != null && h.getHoraFin() != null)
                .filter(h -> h.getHoraInicio().isBefore(h.getHoraFin()))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardarHorarios(
            List<horario> horarios,
            Integer idPsicologo) {

        // Bloquear al psicologo mientras se modifican
        // sus horarios de disponibilidad.
        psicologoRepository.buscarConBloqueo(idPsicologo)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El profesional no existe"));

        if (horarios == null || horarios.size() != 7) {

            throw new IllegalArgumentException(
                    "Debes configurar los siete dias de la semana");
        }

        Set<String> diasProcesados = new HashSet<>();

        for (horario h : horarios) {

            validarHorario(h);

            if (!diasProcesados.add(h.getDiaSemana())) {

                throw new IllegalArgumentException(
                        "Existen dias duplicados en el horario");
            }
        }

        List<horario> existentes =
                getHorarios(idPsicologo);

        LocalDateTime ahora = LocalDateTime.now(
                ZoneId.of("America/Costa_Rica"));

        List<cita> citasFuturas = citaRepository
                .findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(
                        idPsicologo,
                        ahora.toLocalDate(),
                        LocalDate.of(9999, 12, 31))
                .stream()
                .filter(c -> !"CANCELADA".equalsIgnoreCase(
                        c.getEstado()))
                .filter(c -> !"COMPLETADA".equalsIgnoreCase(
                        c.getEstado()))
                .filter(c -> !c.getFecha()
                        .atTime(c.getHora())
                        .isBefore(ahora))
                .toList();

        // Validar que los nuevos horarios no afecten
        // las citas previamente registradas.
        for (horario nuevo : horarios) {

            horario anterior = existentes.stream()
                    .filter(h -> nuevo.getDiaSemana()
                            .equalsIgnoreCase(h.getDiaSemana()))
                    .findFirst()
                    .orElse(null);

            validarCitasExistentes(
                    nuevo, anterior, citasFuturas);
        }

        // Guardar los siete dias de disponibilidad.
        for (horario nuevo : horarios) {

            horario guardado = existentes.stream()
                    .filter(h -> nuevo.getDiaSemana()
                            .equalsIgnoreCase(h.getDiaSemana()))
                    .findFirst()
                    .orElseGet(horario::new);

            guardado.setIdPsicologo(idPsicologo);
            guardado.setDiaSemana(nuevo.getDiaSemana());
            guardado.setActivo(nuevo.isActivo());
            guardado.setHoraInicio(nuevo.getHoraInicio());
            guardado.setHoraFin(nuevo.getHoraFin());

            guardado.setDuracionSesion(
                    nuevo.getDuracionSesion());

            horarioRepository.save(guardado);
        }
    }

    private void validarHorario(horario h) {

        if (!DIAS.contains(h.getDiaSemana())) {

            throw new IllegalArgumentException(
                    "Dia de la semana no valido");
        }

        if (h.getDuracionSesion() == null
                || !DURACIONES.contains(
                        h.getDuracionSesion())) {

            throw new IllegalArgumentException(
                    "La duracion de sesion no es valida");
        }

        LocalTime inicio = h.getHoraInicio();
        LocalTime fin = h.getHoraFin();

        if (inicio == null || fin == null
                || !inicio.isBefore(fin)) {

            throw new IllegalArgumentException(
                    "Las horas de " + h.getDiaSemana()
                    + " no son validas");
        }

        if (h.isActivo()) {

            long minutos =
                    Duration.between(inicio, fin)
                            .toMinutes();

            if (minutos < h.getDuracionSesion()) {

                throw new IllegalArgumentException(
                        "El horario de " + h.getDiaSemana()
                        + " es menor que la duracion de sesion");
            }
        }
    }

    private void validarCitasExistentes(
            horario nuevo,
            horario anterior,
            List<cita> citasFuturas) {

        for (cita c : citasFuturas) {

            String diaCita = c.getFecha()
                    .getDayOfWeek()
                    .getDisplayName(
                            TextStyle.FULL,
                            Locale.forLanguageTag("es-CR"));

            if (!diaCita.equalsIgnoreCase(
                    nuevo.getDiaSemana())) {

                continue;
            }

            String detalle = c.getFecha()
                    + " a las " + c.getHora();

            if (!nuevo.isActivo()) {

                throw new IllegalArgumentException(
                        "No puedes desactivar "
                        + nuevo.getDiaSemana()
                        + ". Existe una cita programada el "
                        + detalle);
            }

            if (anterior != null
                    && !Objects.equals(
                            anterior.getDuracionSesion(),
                            nuevo.getDuracionSesion())) {

                throw new IllegalArgumentException(
                        "No puedes cambiar la duracion "
                        + "mientras existan citas futuras el "
                        + nuevo.getDiaSemana());
            }

            LocalDateTime inicioCita =
                    c.getFecha().atTime(c.getHora());

            LocalDateTime finCita = inicioCita
                    .plusMinutes(c.getDuracionSesion() != null
                            ? c.getDuracionSesion() : nuevo.getDuracionSesion());

            LocalDateTime inicioHorario =
                    c.getFecha().atTime(
                            nuevo.getHoraInicio());

            LocalDateTime finHorario =
                    c.getFecha().atTime(
                            nuevo.getHoraFin());

            if (inicioCita.isBefore(inicioHorario)
                    || finCita.isAfter(finHorario)) {

                throw new IllegalArgumentException(
                        "El nuevo horario afecta una cita "
                        + "programada el " + detalle);
            }

            long diferencia = Duration.between(
                    inicioHorario, inicioCita).toMinutes();

            long bloque =
                    nuevo.getDuracionSesion() + 10L;

            if (diferencia % bloque != 0) {

                throw new IllegalArgumentException(
                        "El nuevo horario no es compatible "
                        + "con la cita del " + detalle);
            }
        }
    }
}
