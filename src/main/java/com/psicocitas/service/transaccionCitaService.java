
package com.psicocitas.service;

import com.psicocitas.domain.transaccionCita;
import com.psicocitas.repository.transaccionCitaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;

import java.util.Set;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
@RequiredArgsConstructor
public class transaccionCitaService {

    private final Mensajes textos;

    private final transaccionCitaRepository
            transaccionCitaRepository;

    private static final ZoneId ZONA =
            ZoneId.of("America/Costa_Rica");

    private static final Set<String> OPERACIONES =
            Set.of(
                    "RESERVACION",
                    "CIERRE",
                    "CANCELACION",
                    "REPROGRAMACION"
            );

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(
            Integer idCita,
            Integer idUsuario,
            String tipoOperacion,
            LocalDate fechaAnterior,
            LocalTime horaAnterior,
            LocalDate fechaNueva,
            LocalTime horaNueva,
            String estadoAnterior,
            String estadoNuevo) {

        if (idCita == null
                || idUsuario == null
                || tipoOperacion == null
                || estadoNuevo == null) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.losDatosDeLaTransaccionSon"));
        }

        if (!OPERACIONES.contains(tipoOperacion)) {

            throw new IllegalArgumentException(
                    textos.get("mensaje.elTipoDeOperacionNoEs"));
        }

        transaccionCita registro =
                new transaccionCita();

        registro.setIdCita(idCita);

        registro.setIdUsuario(idUsuario);

        registro.setTipoOperacion(tipoOperacion);

        registro.setFechaOperacion(
                LocalDateTime.now(ZONA));

        registro.setFechaAnterior(fechaAnterior);

        registro.setHoraAnterior(horaAnterior);

        registro.setFechaNueva(fechaNueva);

        registro.setHoraNueva(horaNueva);

        registro.setEstadoAnterior(estadoAnterior);

        registro.setEstadoNuevo(estadoNuevo);

        transaccionCitaRepository.saveAndFlush(
                registro);
    }

    @Transactional(readOnly = true)
    public List<transaccionCita> consultarPorCita(
            Integer idCita) {

        return transaccionCitaRepository
                .findByIdCitaOrderByFechaOperacionDesc(
                        idCita);
    }

    @Transactional(readOnly = true)
    public List<transaccionCita> consultarPorUsuario(
            Integer idUsuario) {

        return transaccionCitaRepository
                .findByIdUsuarioOrderByFechaOperacionDesc(
                        idUsuario);
    }

    @Transactional(readOnly = true)
    public List<transaccionCita> consultarTodas() {

        return transaccionCitaRepository
                .findAllByOrderByFechaOperacionDesc();
    }
}
