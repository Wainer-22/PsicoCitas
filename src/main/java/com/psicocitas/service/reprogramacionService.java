
package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.paciente;
import com.psicocitas.domain.psicologo;

import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.psicologoRepository;

import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class reprogramacionService {

    private final citaRepository citaRepository;
    private final psicologoRepository psicologoRepository;
    private final reservaService reservaService;
    private final transaccionCitaService transaccionCitaService;
    private final EntityManager entityManager;
    private final recordatorioService recordatorioService;

    private static final ZoneId ZONA =
            ZoneId.of("America/Costa_Rica");

    private static final Set<String> ESTADOS_ACTIVOS =
            Set.of(
                    "PROGRAMADA",
                    "CONFIRMADA",
                    "REPROGRAMADA"
            );

    @Transactional(readOnly = true)
    public cita obtenerCita(
            Integer idUsuario,
            Integer idCita) {

        paciente pacienteActual =
                reservaService.obtenerPaciente(idUsuario);

        cita citaActual = citaRepository
                .findByIdCitaAndIdPaciente(
                        idCita,
                        pacienteActual.getIdPaciente())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "La cita no existe"));

        validarCita(citaActual);

        return citaActual;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reprogramar(
            Integer idUsuario,
            Integer idCita,
            LocalDateTime original,
            LocalDate nuevaFecha,
            LocalTime nuevaHora) {

        paciente pacienteActual =
                reservaService.bloquearPaciente(idUsuario);

        if (nuevaFecha == null || nuevaHora == null) {

            throw new IllegalArgumentException(
                    "Selecciona la nueva fecha y hora");
        }

        cita citaActual = citaRepository
                .findByIdCitaAndIdPaciente(
                        idCita,
                        pacienteActual.getIdPaciente())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "La cita no existe"));

        Integer idPsicologo =
                citaActual.getIdPsicologo();

        psicologo profesional = psicologoRepository
                .buscarConBloqueo(idPsicologo)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El profesional no existe"));

        entityManager.refresh(citaActual);

        if (!pacienteActual.getIdPaciente()
                .equals(citaActual.getIdPaciente())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La cita no existe");
        }

        if (!idPsicologo.equals(
                citaActual.getIdPsicologo())) {

            throw new IllegalArgumentException(
                    "La cita ha cambiado. Intenta nuevamente");
        }

        validarCita(citaActual);

        if (!citaActual.getFecha().atTime(citaActual.getHora()).equals(original)) {
            throw new IllegalArgumentException("La cita cambió. Revisa el horario actual antes de continuar.");
        }

        if (!profesional.isActivo()
                || profesional.getUsuario() == null
                || !profesional.getUsuario().isActivo()
                || !"PSICOLOGO".equals(
                        profesional.getUsuario().getRol())) {

            throw new IllegalArgumentException(
                    "El profesional no está disponible");
        }

        LocalDateTime nuevaFechaHora =
                nuevaFecha.atTime(nuevaHora);

        if (!nuevaFechaHora.isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    "No puedes seleccionar una fecha pasada");
        }

        if (nuevaFecha.equals(citaActual.getFecha())
                && nuevaHora.equals(citaActual.getHora())) {

            throw new IllegalArgumentException(
                    "Selecciona un horario diferente");
        }

        Set<LocalTime> disponibles =
                reservaService.consultarHoras(
                        idPsicologo,
                        nuevaFecha);

        if (!disponibles.contains(nuevaHora)) {

            throw new IllegalArgumentException(
                    "El nuevo horario ya no está disponible");
        }

        reservaService.validarSolapamientoPaciente(
                pacienteActual.getIdPaciente(),
                idPsicologo,
                nuevaFecha,
                nuevaHora,
                idCita);

        LocalDate fechaAnterior =
                citaActual.getFecha();

        LocalTime horaAnterior =
                citaActual.getHora();

        String estadoAnterior =
                citaActual.getEstado();

        citaActual.setFecha(nuevaFecha);
        citaActual.setHora(nuevaHora);
        citaActual.setDuracionSesion(reservaService.obtenerDuracion(idPsicologo, nuevaFecha));
        citaActual.setEstado("REPROGRAMADA");

        citaRepository.saveAndFlush(citaActual);
        recordatorioService.programar(pacienteActual, citaActual);

        transaccionCitaService.registrar(
                citaActual.getIdCita(),
                idUsuario,
                "REPROGRAMACION",
                fechaAnterior,
                horaAnterior,
                nuevaFecha,
                nuevaHora,
                estadoAnterior,
                "REPROGRAMADA"
        );
    }

    private void validarCita(cita citaActual) {

        if (!ESTADOS_ACTIVOS.contains(
                citaActual.getEstado())) {

            throw new IllegalArgumentException(
                    "Esta cita no se puede reprogramar");
        }

        LocalDateTime fechaHora =
                citaActual.getFecha()
                        .atTime(citaActual.getHora());

        if (!fechaHora.isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    "No puedes reprogramar una cita pasada");
        }
    }
}
