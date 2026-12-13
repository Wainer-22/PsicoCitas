package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.paciente;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.pacienteRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class pacienteService {

    private final pacienteRepository pacienteRepository;
    private final citaRepository citaRepository;
    private final psicologoService psicologoService;
    private final reservaService reservaService;

    private static final Set<String> ESTADOS_ACTIVOS =
            Set.of("PROGRAMADA", "CONFIRMADA", "REPROGRAMADA");

    public record Resumen(String nombre, int proximas, int realizadas, int canceladas,
            long profesionales, cita proxima, String profesional) {
    }

    @Transactional(readOnly = true)
    public List<cita> getHistorial(Integer idUsuario, LocalDate inicio, LocalDate fin) {
        var actual = reservaService.obtenerPaciente(idUsuario);
        if (inicio != null && fin != null && inicio.isAfter(fin)) {
            throw new IllegalArgumentException("La fecha final debe ser igual o posterior a la inicial.");
        }
        return citaRepository.consultarHistorial(actual.getIdPaciente(), inicio, fin);
    }

    public static boolean esProxima(cita cita, LocalDateTime ahora) {
        return ESTADOS_ACTIVOS.contains(cita.getEstado())
                && cita.getFecha().atTime(cita.getHora()).isAfter(ahora);
    }

    @Transactional(readOnly = true)
    public Resumen getResumen(Integer idUsuario) {
        var actual = reservaService.obtenerPaciente(idUsuario);
        var citas = citaRepository.findByIdPacienteOrderByFechaDescHoraDesc(actual.getIdPaciente());
        var ahora = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        int proximas = 0;
        int realizadas = 0;
        int canceladas = 0;
        cita proxima = null;

        // La consulta viene de la más reciente a la más antigua.
        for (var cita : citas) {
            if (esProxima(cita, ahora)) {
                proximas++;
                proxima = cita;
            } else if ("COMPLETADA".equals(cita.getEstado())) {
                realizadas++;
            } else if ("CANCELADA".equals(cita.getEstado())) {
                canceladas++;
            }
        }

        long profesionales = psicologoService.getPsicologosActivos().size();
        String profesional = null;
        if (proxima != null) {
            var cuenta = proxima.getPsicologo().getUsuario();
            profesional = cuenta.getNombre() + " " + cuenta.getApellidos();
        }
        return new Resumen(actual.getUsuario().getNombre(), proximas, realizadas,
                canceladas, profesionales, proxima, profesional);
    }

    @Transactional(readOnly = true)
    public List<paciente> getPacientes(boolean activo) {
        if (activo) {
            return pacienteRepository.findByActivoTrue();
        } else {
            return pacienteRepository.findAll();
        }
    }

    @Transactional(readOnly = true)
    public Optional<paciente> getPaciente(Integer idPaciente) {
        return pacienteRepository.findById(idPaciente);
    }

    @Transactional
    public void save(paciente paciente) {

        if (pacienteRepository.existsByCorreo(
                paciente.getCorreo())) {
            throw new IllegalArgumentException(
                    "El correo ya se encuentra registrado");
        }

        pacienteRepository.save(paciente);
    }
}