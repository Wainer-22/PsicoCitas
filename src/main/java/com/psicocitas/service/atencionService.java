package com.psicocitas.service;

import com.psicocitas.domain.cita;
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

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final Set<String> ACTIVAS = Set.of("PROGRAMADA", "CONFIRMADA", "REPROGRAMADA");
    private static final Set<String> RESULTADOS = Set.of("COMPLETADA", "INASISTENCIA");

    private final psicologoRepository profesionales;
    private final citaRepository citas;
    private final reservaService reservas;
    private final transaccionCitaService transacciones;

    public record Sesion(cita actual, LocalDateTime fin, boolean pendiente, boolean permiteCierre) {}

    private Integer profesional(Integer idUsuario) {
        return profesionales.findByUsuario_IdUsuario(idUsuario)
                .filter(p -> p.isActivo() && p.getUsuario().isActivo())
                .filter(p -> "PSICOLOGO".equals(p.getUsuario().getRol()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN))
                .getIdPsicologo();
    }

    private Sesion evaluar(cita actual, LocalDateTime ahora) {
        boolean pendiente = ACTIVAS.contains(actual.getEstado());
        var fin = actual.getFecha().atTime(actual.getHora()).plusMinutes(reservas.duracionDe(actual));
        return new Sesion(actual, fin, pendiente, pendiente && !ahora.isBefore(fin));
    }

    @Transactional(readOnly = true)
    public List<Sesion> listar(Integer idUsuario) {
        var ahora = LocalDateTime.now(ZONA);
        return citas.findByIdPsicologoOrderByFechaDescHoraDesc(profesional(idUsuario))
                .stream().map(c -> evaluar(c, ahora)).toList();
    }

    @Transactional
    public void cerrar(Integer idUsuario, Integer idCita, LocalDateTime horario, String resultado) {
        if (!RESULTADOS.contains(resultado)) {
            throw new IllegalArgumentException("Selecciona Realizada o Inasistencia.");
        }
        var actual = citas.findByIdCitaAndIdPsicologo(idCita, profesional(idUsuario))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!actual.getFecha().atTime(actual.getHora()).equals(horario)) {
            throw new IllegalArgumentException("La cita cambió de horario. Revisa la lista actualizada.");
        }
        var sesion = evaluar(actual, LocalDateTime.now(ZONA));
        if (!sesion.pendiente()) {
            throw new IllegalArgumentException("La cita está cancelada o ya tiene un resultado.");
        }
        if (!sesion.permiteCierre()) {
            throw new IllegalArgumentException("Espera hasta que termine la sesión.");
        }

        String anterior = actual.getEstado();
        actual.setEstado(resultado);
        transacciones.registrar(idCita, idUsuario, "CIERRE", actual.getFecha(), actual.getHora(),
                actual.getFecha(), actual.getHora(), anterior, resultado);
    }
}
