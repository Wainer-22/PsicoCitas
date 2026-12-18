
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

    private final Mensajes textos;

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
                                textos.get("mensaje.laCitaNoExiste")));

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
                    textos.get("mensaje.seleccionaLaNuevaFechaYHora"));
        }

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

        psicologo profesional = psicologoRepository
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

        validarCita(citaActual);

        if (!citaActual.getFecha().atTime(citaActual.getHora()).equals(original)) {
            throw new IllegalArgumentException(textos.get("mensaje.laCitaCambioRevisaElHorario"));
        }

        if (!profesional.isActivo()
                || profesional.getUsuario() == null
                || !profesional.getUsuario().isActivo()
                || !"PSICOLOGO".equals(
                        profesional.getUsuario().getRol())) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.elProfesionalNoEstaDisponible"));
        }

        LocalDateTime nuevaFechaHora =
                nuevaFecha.atTime(nuevaHora);

        if (!nuevaFechaHora.isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.noPuedesSeleccionarUnaFechaPasada"));
        }

        if (nuevaFecha.equals(citaActual.getFecha())
                && nuevaHora.equals(citaActual.getHora())) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.seleccionaUnHorarioDiferente"));
        }

        Integer duracion = reservaService.consultarTurnos(idPsicologo, nuevaFecha).get(nuevaHora);
        if (duracion == null) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.elNuevoHorarioYaNoEsta"));
        }

        reservaService.validarSolapamientoPaciente(
                pacienteActual.getIdPaciente(),
                duracion,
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
        citaActual.setDuracionSesion(duracion);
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
                    textos.get("mensaje.estaCitaNoSePuedeReprogramar"));
        }

        LocalDateTime fechaHora =
                citaActual.getFecha()
                        .atTime(citaActual.getHora());

        if (!fechaHora.isAfter(
                LocalDateTime.now(ZONA))) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.noPuedesReprogramarUnaCitaPasada"));
        }
    }
}
