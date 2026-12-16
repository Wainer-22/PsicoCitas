package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.psicologo;
import java.time.LocalDate;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.psicologoRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class atencionService {

    private final Mensajes textos;

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final Set<String> ACTIVAS = Set.of("PROGRAMADA", "CONFIRMADA", "REPROGRAMADA");
    private static final Set<String> RESULTADOS = Set.of("COMPLETADA", "INASISTENCIA");

    private final psicologoRepository profesionales;
    private final citaRepository citas;
    private final reservaService reservas;
    private final transaccionCitaService transacciones;

    public record Sesion(cita actual, LocalDateTime fin, boolean pendiente, boolean permiteCierre) {}

    psicologo profesional(Integer idUsuario) {
        return profesionales.findByUsuario_IdUsuario(idUsuario)
                .filter(p -> p.isActivo() && p.getUsuario().isActivo())
                .filter(p -> "PSICOLOGO".equals(p.getUsuario().getRol()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    Sesion evaluar(cita actual, LocalDateTime ahora) {
        return evaluar(actual, ahora, reservas.duracionDe(actual));
    }

    Sesion evaluar(cita actual, LocalDateTime ahora, int duracion) {
        boolean pendiente = ACTIVAS.contains(actual.getEstado());
        var fin = actual.getFecha().atTime(actual.getHora()).plusMinutes(duracion);
        return new Sesion(actual, fin, pendiente, pendiente && !ahora.isBefore(fin));
    }

    public record Resumen(String nombre, String especialidad, LocalDate fecha, List<Sesion> hoy,
            long proximas, long realizadas, long pendientes) {}

    @Transactional(readOnly = true)
    public Resumen getResumen(Integer idUsuario) {
        var perfil = profesional(idUsuario);
        Integer id = perfil.getIdPsicologo();
        var ahora = LocalDateTime.now(ZONA);
        var hoy = ahora.toLocalDate();
        var sesiones = citas.findByIdPsicologoAndFechaAndEstadoNotOrderByHoraAsc(id, hoy, "CANCELADA")
                .stream().map(c -> evaluar(c, ahora)).toList();

        long proximas = citas.countByIdPsicologoAndEstadoInAndFechaAfter(id, ACTIVAS, hoy)
                + sesiones.stream().filter(s -> s.pendiente()
                        && s.actual().getHora().isAfter(ahora.toLocalTime())).count();

        // Una cita antigua sin duración registrada podría terminar después de medianoche.
        var ayer = hoy.minusDays(1);
        long pendientes = citas.countByIdPsicologoAndEstadoInAndFechaBefore(id, ACTIVAS, ayer)
                + citas.findByIdPsicologoAndFecha(id, ayer).stream()
                        .filter(c -> ACTIVAS.contains(c.getEstado()) && evaluar(c, ahora).permiteCierre()).count()
                + sesiones.stream().filter(Sesion::permiteCierre).count();

        return new Resumen(perfil.getUsuario().getNombre(), perfil.getEspecialidad().getNombre(),
                hoy, sesiones, proximas, citas.countByIdPsicologoAndEstado(id, "COMPLETADA"), pendientes);
    }

    @Transactional(readOnly = true)
    public List<Sesion> listar(Integer idUsuario) {
        var ahora = LocalDateTime.now(ZONA);
        return citas.findByIdPsicologoOrderByFechaDescHoraDesc(profesional(idUsuario).getIdPsicologo())
                .stream().map(c -> evaluar(c, ahora)).toList();
    }

    @Transactional
    public void cerrar(Integer idUsuario, Integer idCita, LocalDateTime horario, String resultado) {
        if (!RESULTADOS.contains(resultado)) {
            throw new IllegalArgumentException(textos.get("mensaje.seleccionaRealizadaOInasistencia"));
        }
        var actual = citas.findByIdCitaAndIdPsicologo(idCita, profesional(idUsuario).getIdPsicologo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!actual.getFecha().atTime(actual.getHora()).equals(horario)) {
            throw new IllegalArgumentException(textos.get("mensaje.laCitaCambioDeHorarioRevisa"));
        }
        var sesion = evaluar(actual, LocalDateTime.now(ZONA));
        if (!sesion.pendiente()) {
            throw new IllegalArgumentException(textos.get("mensaje.laCitaEstaCanceladaOYa"));
        }
        if (!sesion.permiteCierre()) {
            throw new IllegalArgumentException(textos.get("mensaje.esperaHastaQueTermineLaSesion"));
        }

        String anterior = actual.getEstado();
        actual.setEstado(resultado);
        transacciones.registrar(idCita, idUsuario, "CIERRE", actual.getFecha(), actual.getHora(),
                actual.getFecha(), actual.getHora(), anterior, resultado);
    }
}
