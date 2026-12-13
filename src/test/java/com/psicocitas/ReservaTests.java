package com.psicocitas;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.horario;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.horarioRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.reservaService;
import com.psicocitas.service.transaccionCitaService;
import jakarta.persistence.EntityManager;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReservaTests {

    private final citaRepository citas = mock(citaRepository.class);
    private final horarioRepository horarios = mock(horarioRepository.class);
    private final reservaService servicio = new reservaService(citas, mock(pacienteRepository.class),
            mock(psicologoRepository.class), horarios, mock(transaccionCitaService.class),
            mock(EntityManager.class));
    private final LocalDate lunes = LocalDate.now(ZoneId.of("America/Costa_Rica"))
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    @Test
    void periodoCoincideConHorasYRespetaDescansoYCancelaciones() {
        var turno = new horario();
        turno.setDiaSemana("Lunes");
        turno.setActivo(true);
        turno.setDuracionSesion(50);
        turno.setHoraInicio(LocalTime.of(9, 0));
        turno.setHoraFin(LocalTime.of(11, 0));
        when(horarios.findByIdPsicologoOrderByIdHorarioAsc(2)).thenReturn(List.of(turno));

        var ocupada = new cita();
        ocupada.setFecha(lunes);
        ocupada.setHora(LocalTime.of(9, 0));
        var cancelada = new cita();
        cancelada.setFecha(lunes);
        cancelada.setHora(LocalTime.of(10, 0));
        cancelada.setEstado("CANCELADA");
        var lista = List.of(ocupada, cancelada);
        when(citas.findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(2, lunes, lunes.plusDays(7)))
                .thenReturn(lista);
        when(citas.findByIdPsicologoAndFecha(2, lunes)).thenReturn(lista);

        var dias = servicio.consultarPeriodo(2, lunes);
        assertEquals(8, dias.size());
        assertEquals(1, dias.getFirst().cupos());
        assertEquals(0, dias.get(1).cupos());
        assertEquals(2, dias.getLast().cupos());
        assertEquals(lunes.plusDays(7), dias.getLast().fecha());
        assertEquals(Set.of(LocalTime.of(10, 0)), servicio.consultarHoras(2, lunes));
    }

    @Test
    void noHayCuposSinHorarioOPasado() {
        assertTrue(servicio.consultarPeriodo(2, lunes).stream().allMatch(d -> d.cupos() == 0));
        assertTrue(servicio.consultarHoras(2, lunes.minusDays(8)).isEmpty());
    }
}
