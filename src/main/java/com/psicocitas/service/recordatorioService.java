package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.paciente;
import com.psicocitas.domain.recordatorio;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.recordatorioRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class recordatorioService {

    private final Mensajes textos;

    private final recordatorioRepository recordatorios;
    private final pacienteRepository pacientes;
    private final citaRepository citas;
    public static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Set<String> CANALES = Set.of("CORREO", "SMS", "AMBOS");

    @Transactional(readOnly = true)
    public List<recordatorio> getBitacora(Integer idPaciente) {
        return recordatorios.findByCita_IdPacienteOrderByFechaCitaDescCanalAsc(idPaciente);
    }

    private paciente bloquear(Integer idPaciente) {
        return pacientes.buscarConBloqueo(idPaciente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardarCanal(Integer idPaciente, String canal) {
        if (canal == null || !CANALES.contains(canal)) {
            throw new IllegalArgumentException(textos.get("validacion.seleccionaUnCanalValido"));
        }
        var actual = bloquear(idPaciente);
        actual.setCanalRecordatorio(canal);
        actualizar(actual, LocalDateTime.now(ZONA), false);
    }

    // Las operaciones de reserva ya mantienen el bloqueo del paciente.
    @Transactional(propagation = Propagation.MANDATORY)
    public void programar(paciente actual, cita sesion) {
        sincronizar(actual, sesion, LocalDateTime.now(ZONA), false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void procesar(Integer idPaciente, LocalDateTime ahora) {
        actualizar(bloquear(idPaciente), ahora, true);
    }

    private void actualizar(paciente actual, LocalDateTime ahora, boolean automatico) {
        var futuras = citas.findByIdPacienteAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(
                actual.getIdPaciente(), ahora.toLocalDate());
        for (var sesion : futuras) {
            sincronizar(actual, sesion, ahora, automatico);
        }
        for (var aviso : recordatorios.buscarVencidos(actual.getIdPaciente(), ahora)) {
            aviso.setEstado("CANCELADO");
        }
    }

    private boolean modificable(recordatorio aviso) {
        return "PENDIENTE".equals(aviso.getEstado()) || "ERROR".equals(aviso.getEstado());
    }

    private boolean vigente(paciente actual, cita sesion, LocalDateTime ahora) {
        return actual.isActivo() && actual.getUsuario() != null && actual.getUsuario().isActivo()
                && "PACIENTE".equals(actual.getUsuario().getRol()) && pacienteService.esProxima(sesion, ahora);
    }

    private void sincronizar(paciente actual, cita sesion, LocalDateTime ahora, boolean automatico) {
        var fecha = sesion.getFecha().atTime(sesion.getHora());
        var canal = actual.getCanalRecordatorio();
        var elegidos = "AMBOS".equals(canal) ? List.of("CORREO", "SMS") : List.of(canal);
        var anteriores = recordatorios.findByCita_IdCita(sesion.getIdCita());
        boolean activa = vigente(actual, sesion, ahora);
        for (var aviso : anteriores) {
            if (modificable(aviso) && (!activa || !fecha.equals(aviso.getFechaCita())
                    || !elegidos.contains(aviso.getCanal()))) {
                aviso.setEstado("CANCELADO");
            }
        }
        if (!activa) {
            return;
        }
        for (String elegido : elegidos) {
            var aviso = anteriores.stream()
                    .filter(r -> fecha.equals(r.getFechaCita()) && elegido.equals(r.getCanal()))
                    .findFirst().orElseGet(() -> {
                        var nuevo = new recordatorio();
                        nuevo.setCita(sesion);
                        nuevo.setCanal(elegido);
                        nuevo.setFechaCita(fecha);
                        return recordatorios.save(nuevo);
                    });
            if ("CANCELADO".equals(aviso.getEstado())) {
                // Solo se cancelan avisos pendientes o fallidos. Un fallo requiere reintento manual.
                aviso.setEstado(aviso.getIntentos() == 0 ? "PENDIENTE" : "ERROR");
            }
            if (automatico && "PENDIENTE".equals(aviso.getEstado()) && !ahora.isBefore(aviso.getProgramado())) {
                simular(aviso, ahora, false);
            }
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void enviar(Integer idPaciente, Integer idRecordatorio, boolean reintentar, boolean fallo) {
        var actual = bloquear(idPaciente);
        var aviso = recordatorios.findByIdRecordatorioAndCita_IdPaciente(idRecordatorio, idPaciente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var sesion = aviso.getCita();
        var ahora = LocalDateTime.now(ZONA);
        var esperado = reintentar ? "ERROR" : "PENDIENTE";
        if (!esperado.equals(aviso.getEstado()) || !vigente(actual, sesion, ahora)
                || !aviso.getFechaCita().equals(sesion.getFecha().atTime(sesion.getHora()))
                || !("AMBOS".equals(actual.getCanalRecordatorio())
                    || aviso.getCanal().equals(actual.getCanalRecordatorio()))) {
            throw new IllegalArgumentException(textos.get("mensaje.esteRecordatorioYaNoAdmiteEsa"));
        }
        simular(aviso, ahora, fallo);
    }

    private void simular(recordatorio aviso, LocalDateTime ahora, boolean fallo) {
        aviso.setUltimoIntento(ahora);
        aviso.setIntentos(aviso.getIntentos() + 1);
        if (fallo) {
            aviso.setEstado("ERROR");
            return;
        }
        var cuenta = aviso.getCita().getPsicologo().getUsuario();
        aviso.setMensaje(aviso.getFechaCita().format(FORMATO) + " · "
                + cuenta.getNombre() + " " + cuenta.getApellidos());
        aviso.setEstado("SIMULADO");
    }
}
