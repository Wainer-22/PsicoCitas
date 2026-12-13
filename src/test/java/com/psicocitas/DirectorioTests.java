package com.psicocitas;

import com.psicocitas.domain.horario;
import com.psicocitas.domain.psicologo;
import com.psicocitas.domain.usuario;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.horarioRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.service.horarioService;
import com.psicocitas.service.psicologoService;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DirectorioTests {

    private final psicologoRepository profesionales = mock(psicologoRepository.class);
    private final psicologoService servicio = new psicologoService(profesionales);

    @Test
    void directorioYPerfilExigenUnaCuentaActivaDePsicologo() {
        var cuenta = new usuario();
        var profesional = new psicologo();
        when(profesionales.findByActivoTrue()).thenReturn(List.of(profesional));
        when(profesionales.findById(1)).thenReturn(Optional.of(profesional));
        assertTrue(servicio.getPsicologosActivos().isEmpty());
        profesional.setUsuario(cuenta);
        cuenta.setRol("PACIENTE");
        assertTrue(servicio.getPsicologoActivo(1).isEmpty());
        cuenta.setRol("PSICOLOGO");
        cuenta.setActivo(false);
        assertTrue(servicio.getPsicologosActivos().isEmpty());
        assertTrue(servicio.getPsicologoActivo(1).isEmpty());
        cuenta.setActivo(true);
        assertEquals(List.of(profesional), servicio.getPsicologosActivos());
        assertSame(profesional, servicio.getPsicologoActivo(1).orElseThrow());
        profesional.setActivo(false);
        assertTrue(servicio.getPsicologoActivo(1).isEmpty());
    }

    @Test
    void directorioVacioYPerfilInexistente() {
        assertTrue(servicio.getPsicologosActivos().isEmpty());
        assertTrue(servicio.getPsicologoActivo(123).isEmpty());
    }

    @Test
    void horarioSemanalOrdenadoSinDiasInactivosNiIncompletos() {
        var repositorio = mock(horarioRepository.class);
        var servicioHorarios = new horarioService(repositorio, mock(citaRepository.class), profesionales);
        var lunes = jornada("lunes");
        var martes = jornada("Martes");
        var jueves = jornada("Jueves");
        jueves.setActivo(false);
        var viernes = jornada("Viernes");
        viernes.setHoraFin(null);
        when(repositorio.findByIdPsicologoOrderByIdHorarioAsc(7))
                .thenReturn(List.of(viernes, martes, jueves, lunes));
        assertEquals(List.of(lunes, martes), servicioHorarios.getHorariosActivos(7));
        assertTrue(servicioHorarios.getHorariosActivos(8).isEmpty());
    }

    private horario jornada(String dia) {
        var jornada = new horario();
        jornada.setActivo(true);
        jornada.setDiaSemana(dia);
        jornada.setHoraInicio(LocalTime.of(8, 0));
        jornada.setHoraFin(LocalTime.of(16, 0));
        return jornada;
    }
}
