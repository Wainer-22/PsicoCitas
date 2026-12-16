package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.form.PerfilPacienteForm;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.transaction.annotation.Isolation;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class pacienteService {

    private final Mensajes textos;

    private final pacienteRepository pacienteRepository;
    private final citaRepository citaRepository;
    private final psicologoService psicologoService;
    private final reservaService reservaService;
    private final usuarioService usuarioService;
    private final recordatorioService recordatorioService;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher eventos;

    @Transactional(readOnly = true)
    public PerfilPacienteForm getPerfil(Integer idUsuario) {
        var actual = reservaService.obtenerPaciente(idUsuario);
        var cuenta = actual.getUsuario();
        var perfil = new PerfilPacienteForm();
        perfil.setNombre(cuenta.getNombre());
        perfil.setApellidos(cuenta.getApellidos());
        perfil.setCorreo(cuenta.getCorreo());
        perfil.setTelefono(actual.getTelefono());
        perfil.setCanalRecordatorio(actual.getCanalRecordatorio());
        return perfil;
    }

    public static class ErrorPerfil extends RuntimeException {
        public final String campo;

        ErrorPerfil(String campo, String mensaje) {
            super(mensaje);
            this.campo = campo;
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void actualizarPerfil(Integer idUsuario, PerfilPacienteForm perfil, String sesionActual) {
        var actual = reservaService.bloquearPaciente(idUsuario);
        var cuenta = actual.getUsuario();
        // La cuenta puede estar en la caché de la petición desde el control de acceso.
        entityManager.refresh(cuenta, LockModeType.PESSIMISTIC_WRITE);
        if (!cuenta.isActivo() || !"PACIENTE".equals(cuenta.getRol())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN);
        }
        String correo = perfil.getCorreo();
        boolean nuevaClave = !perfil.getContrasena().isEmpty();
        if (nuevaClave || !correo.equalsIgnoreCase(cuenta.getCorreo())) {
            if (!usuarioService.validarClave(cuenta, perfil.getContrasenaActual())) {
                throw new ErrorPerfil("contrasenaActual", textos.get("mensaje.ingresaTuContrasenaActualCorrecta"));
            }
        }
        if (usuarioService.correoEnUso(correo, idUsuario)
                || pacienteRepository.existsByCorreoIgnoreCaseAndIdPacienteNot(correo, actual.getIdPaciente())) {
            throw new ErrorPerfil("correo", textos.get("mensaje.elCorreoYaSeEncuentraRegistrado"));
        }

        cuenta.setNombre(perfil.getNombre().strip());
        cuenta.setApellidos(perfil.getApellidos().strip());
        cuenta.setCorreo(correo);
        if (nuevaClave) {
            usuarioService.cambiarClave(cuenta, perfil.getContrasena());
            eventos.publishEvent(new SesionesUsuario.AccesoModificado(idUsuario, sesionActual));
        }
        actual.setNombre(cuenta.getNombre());
        actual.setApellidos(cuenta.getApellidos());
        actual.setCorreo(correo);
        actual.setTelefono(perfil.getTelefono().strip());
        if (!actual.getCanalRecordatorio().equals(perfil.getCanalRecordatorio())) {
            recordatorioService.guardarCanal(actual.getIdPaciente(), perfil.getCanalRecordatorio());
        }
    }

    private static final Set<String> ESTADOS_ACTIVOS =
            Set.of("PROGRAMADA", "CONFIRMADA", "REPROGRAMADA");

    public record Resumen(String nombre, int proximas, int realizadas, int canceladas,
            long profesionales, cita proxima, String profesional) {
    }

    @Transactional(readOnly = true)
    public List<cita> getProximas(Integer idUsuario) {
        var actual = reservaService.obtenerPaciente(idUsuario);
        var ahora = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        return citaRepository.consultarProximas(actual.getIdPaciente(), ESTADOS_ACTIVOS,
                ahora.toLocalDate(), ahora.toLocalTime().withNano(0));
    }

    @Transactional(readOnly = true)
    public List<cita> getHistorial(Integer idUsuario, LocalDate inicio, LocalDate fin) {
        var actual = reservaService.obtenerPaciente(idUsuario);
        if (inicio != null && fin != null && inicio.isAfter(fin)) {
            throw new IllegalArgumentException(textos.get("mensaje.laFechaFinalDebeSerIgual"));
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

        long profesionales = psicologoService.contarProfesionalesActivos();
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
                    textos.get("mensaje.elCorreoYaSeEncuentraRegistradoDetalle"));
        }

        pacienteRepository.save(paciente);
    }
}
