package com.psicocitas.service;

import com.psicocitas.domain.bloqueoFecha;
import com.psicocitas.domain.cita;
import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.bloqueoFechaRepository;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class bloqueoFechaService {

    private final Mensajes textos;

    public static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    public static final List<String> MOTIVOS = List.of("Vacaciones", "Permiso", "Día feriado", "Ausencia personal");
    private final bloqueoFechaRepository bloqueos;
    private final psicologoRepository profesionales;
    private final pacienteRepository pacientes;
    private final citaRepository citas;
    private final atencionService atenciones;
    private final reservaService reservas;
    private final EntityManager entidades;

    public record Formulario(Integer idBloqueo, Long version, LocalDate inicio, LocalDate fin,
            String motivo, String detalle) {}

    public record Conflicto(Integer id, LocalDateTime horario, String paciente, boolean cancelable) {}

    public List<bloqueoFecha> listar(Integer idUsuario) {
        return bloqueos.findByProfesional_IdPsicologoOrderByFechaInicioDesc(
                atenciones.profesional(idUsuario).getIdPsicologo());
    }

    private bloqueoFecha propio(Integer id, Integer profesional) {
        return bloqueos.findByIdBloqueoAndProfesional_IdPsicologo(id, profesional)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Formulario editar(Integer idUsuario, Integer id) {
        var b = propio(id, atenciones.profesional(idUsuario).getIdPsicologo());
        if (b.getFechaFin().isBefore(LocalDate.now(ZONA))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, textos.get("mensaje.elBloqueoYaFinalizo"));
        }
        return new Formulario(id, b.getVersion(), b.getFechaInicio(), b.getFechaFin(), b.getMotivo(), b.getDetalle());
    }

    private psicologo bloquear(Integer idUsuario) {
        var perfil = atenciones.profesional(idUsuario);
        return profesionales.buscarConBloqueo(perfil.getIdPsicologo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    private bloqueoFecha modificable(Integer id, Integer profesional, Long version, LocalDate hoy) {
        var b = propio(id, profesional);
        if (b.getFechaFin().isBefore(hoy)) {
            throw new IllegalArgumentException(textos.get("mensaje.losBloqueosFinalizadosSonDeSolo"));
        }
        if (!Objects.equals(version, b.getVersion())) {
            throw new IllegalArgumentException(textos.get("mensaje.elBloqueoCambioVuelveAAbrirlo"));
        }
        return b;
    }

    private bloqueoFecha validar(Formulario f, Integer profesional, LocalDate hoy) {
        var b = f.idBloqueo() == null ? new bloqueoFecha()
                : modificable(f.idBloqueo(), profesional, f.version(), hoy);
        if (f.inicio() == null || f.fin() == null || f.fin().isBefore(f.inicio())) {
            throw new IllegalArgumentException(textos.get("mensaje.indicaAmbasFechasEnOrdenCronologico"));
        }
        boolean iniciado = b.getFechaInicio() != null && !b.getFechaInicio().isAfter(hoy);
        if (iniciado && !b.getFechaInicio().equals(f.inicio())) {
            throw new IllegalArgumentException(textos.get("mensaje.unBloqueoActivoDebeConservarLa"));
        }
        if ((!iniciado && f.inicio().isBefore(hoy)) || f.fin().isBefore(hoy) || f.fin().getYear() > 9999) {
            throw new IllegalArgumentException(textos.get("mensaje.seleccionaFechasValidasDesdeHoyEn"));
        }
        if (f.motivo() == null || !MOTIVOS.contains(f.motivo())) {
            throw new IllegalArgumentException(textos.get("mensaje.seleccionaUnMotivoValido"));
        }
        if (f.detalle() != null && f.detalle().length() > 300) {
            throw new IllegalArgumentException(textos.get("mensaje.elDetalleAdmiteHasta300Caracteres"));
        }
        if (bloqueos.enPeriodo(profesional, f.inicio(), f.fin()).stream()
                .anyMatch(otro -> !otro.getIdBloqueo().equals(f.idBloqueo()))) {
            throw new IllegalArgumentException(textos.get("mensaje.elPeriodoCoincideConOtroBloqueo"));
        }
        return b;
    }

    private List<Conflicto> conflictos(Integer profesional, Formulario f, LocalDateTime ahora) {
        LocalDate inicio = f.inicio().isBefore(ahora.toLocalDate()) ? ahora.toLocalDate() : f.inicio();
        return citas.findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(profesional, inicio, f.fin())
                .stream().map(c -> atenciones.evaluar(c, ahora))
                .filter(s -> s.pendiente() && !s.permiteCierre())
                .map(s -> {
                    var c = s.actual();
                    var horario = c.getFecha().atTime(c.getHora());
                    var paciente = c.getPaciente();
                    return new Conflicto(c.getIdCita(), horario, paciente.getNombre() + " " + paciente.getApellidos(),
                            horario.isAfter(ahora));
                }).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<Conflicto> guardar(Integer idUsuario, Formulario f) {
        var perfil = bloquear(idUsuario);
        var ahora = LocalDateTime.now(ZONA);
        var b = validar(f, perfil.getIdPsicologo(), ahora.toLocalDate());
        var pendientes = conflictos(perfil.getIdPsicologo(), f, ahora);
        if (!pendientes.isEmpty()) {
            return pendientes;
        }
        if (b.getIdBloqueo() == null) {
            b.setProfesional(perfil);
            b.setFechaCreacion(ahora);
        }
        b.setFechaInicio(f.inicio());
        b.setFechaFin(f.fin());
        b.setMotivo(f.motivo());
        b.setDetalle(f.detalle() == null || f.detalle().isBlank() ? null : f.detalle().strip());
        bloqueos.saveAndFlush(b);
        return List.of();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Integer idUsuario, Integer id, Long version) {
        var perfil = bloquear(idUsuario);
        var hoy = LocalDate.now(ZONA);
        var b = modificable(id, perfil.getIdPsicologo(), version, hoy);
        if (b.getFechaInicio().isBefore(hoy)) {
            b.setFechaFin(hoy.minusDays(1));
        } else {
            bloqueos.delete(b);
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<Conflicto> cancelar(Integer idUsuario, Formulario f, Integer idCita, LocalDateTime original) {
        var id = atenciones.profesional(idUsuario).getIdPsicologo();
        cita actual = citas.findById(idCita).filter(c -> id.equals(c.getIdPsicologo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        // Mismo orden que reserva y reprogramación para evitar bloqueos cruzados.
        var paciente = pacientes.buscarConBloqueo(actual.getIdPaciente()).orElseThrow();
        bloquear(idUsuario);
        entidades.refresh(actual, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        var ahora = LocalDateTime.now(ZONA);
        validar(f, id, ahora.toLocalDate());
        if (!id.equals(actual.getIdPsicologo()) || !paciente.getIdPaciente().equals(actual.getIdPaciente())
                || !original.equals(actual.getFecha().atTime(actual.getHora()))
                || actual.getFecha().isBefore(f.inicio()) || actual.getFecha().isAfter(f.fin())
                || !original.isAfter(ahora) || !atenciones.evaluar(actual, ahora).pendiente()) {
            throw new IllegalArgumentException(textos.get("mensaje.laCitaCambioOYaComenzo"));
        }
        reservas.registrarCancelacion(idUsuario, paciente, actual,
                "Cancelación por indisponibilidad del profesional", null);
        return conflictos(id, f, ahora);
    }
}
