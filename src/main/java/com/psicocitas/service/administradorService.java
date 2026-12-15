package com.psicocitas.service;

import com.psicocitas.domain.*;
import com.psicocitas.form.UsuarioForm;
import com.psicocitas.repository.*;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class administradorService {

    private final ApplicationEventPublisher eventos;
    private final EntityManager entidades;
    private final usuarioService cuentas;
    private final usuarioRepository usuarios;
    private final pacienteRepository pacientes;
    private final psicologoRepository profesionales;
    private final especialidadRepository especialidades;
    private final citaRepository citas;
    private final atencionService atencion;

    public record Panel(String nombre, long usuarios, long psicologos, long pacientes,
            long especialidades, citaRepository.Totales citas, List<citaRepository.CitaReciente> recientes) {}

    @Transactional(readOnly = true)
    public Panel getPanel(Integer idUsuario) {
        return new Panel(cuentas.getUsuario(idUsuario).getNombre(), usuarios.countByActivoTrue(),
                profesionales.countByActivoTrueAndUsuario_ActivoTrueAndUsuario_Rol("PSICOLOGO"),
                pacientes.countByActivoTrueAndUsuario_ActivoTrueAndUsuario_Rol("PACIENTE"),
                especialidades.countByActivoTrue(), citas.totalesPanel(),
                citas.ultimasRegistradas(PageRequest.of(0, 5)));
    }

    @Transactional(readOnly = true)
    public List<especialidad> getEspecialidades() {
        return especialidades.findByActivoTrue();
    }

    @Transactional(readOnly = true)
    public UsuarioForm getFormulario(Integer id) {
        var cuenta = usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var datos = new UsuarioForm();
        datos.setIdUsuario(id);
        datos.setNombre(cuenta.getNombre());
        datos.setApellidos(cuenta.getApellidos());
        datos.setCorreo(cuenta.getCorreo());
        datos.setRol(cuenta.getRol());
        datos.setActivo(cuenta.isActivo());
        pacientes.findByUsuario_IdUsuario(id).ifPresent(p -> datos.setTelefono(p.getTelefono()));
        profesionales.findByUsuario_IdUsuario(id).ifPresent(p -> {
            p.getAdicionales().forEach(e -> datos.getAdicionales().add(e.getIdEspecialidad()));
            datos.setIdEspecialidad(p.getEspecialidad().getIdEspecialidad());
            datos.setNumeroColegiado(p.getNumeroColegiado());
            datos.setDescripcion(p.getDescripcion());
            datos.setTelefonoProfesional(p.getTelefono());
        });
        return datos;
    }

    @Transactional(readOnly = true)
    public List<usuarioRepository.Cuenta> getCuentas() {
        return usuarios.listarCuentas();
    }

    // Todas las operaciones toman los bloqueos en el mismo orden antes de contar.
    private List<Integer> bloquearAdministradores(Integer actor) {
        var activos = usuarios.bloquearAdministradores();
        if (!activos.contains(actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return activos;
    }

    private usuario bloquearCuenta(Integer id) {
        var cuenta = usuarios.findConBloqueoByIdUsuario(id)
                .orElseThrow(() -> new IllegalArgumentException("La cuenta ya no existe."));
        // El interceptor pudo cargar al administrador antes de esperar el bloqueo.
        entidades.refresh(cuenta);
        return cuenta;
    }

    private void protegerUltimo(List<Integer> activos, Integer id) {
        if (activos.size() == 1 && activos.contains(id)) {
            throw new IllegalArgumentException("Debe quedar al menos un administrador activo. Activa otro antes de continuar.");
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cambiarEstado(Integer actor, usuarioRepository.Cuenta vista) {
        var activos = bloquearAdministradores(actor);
        var id = vista.id();
        var cuenta = bloquearCuenta(id);
        if (cuenta.isActivo() != vista.activo() || !cuenta.getRol().equals(vista.rol())
                || !cuenta.getCorreo().equals(vista.correo())
                || !(cuenta.getNombre() + " " + cuenta.getApellidos()).equals(vista.nombre())) {
            throw new IllegalArgumentException("La cuenta cambió. Revisa sus datos antes de confirmar.");
        }
        boolean activar = !vista.activo();
        if (!activar) {
            protegerUltimo(activos, id);
        }
        var pacienteActual = pacientes.findConBloqueoByUsuario_IdUsuario(id).orElse(null);
        var profesional = profesionales.findConBloqueoByUsuario_IdUsuario(id).orElse(null);
        boolean esPaciente = "PACIENTE".equals(cuenta.getRol());
        boolean esProfesional = "PSICOLOGO".equals(cuenta.getRol());
        if (activar && ((esPaciente && pacienteActual == null) || (esProfesional && profesional == null))) {
            throw new IllegalArgumentException("Completa el perfil desde Usuarios antes de activar la cuenta.");
        }
        if (!activar) {
            comprobarCitas(pacienteActual, profesional);
        }
        cuenta.setActivo(activar);
        if (pacienteActual != null) {
            pacienteActual.setActivo(activar && esPaciente);
        }
        if (profesional != null) {
            profesional.setActivo(activar && esProfesional);
        }
        eventos.publishEvent(new SesionesUsuario.AccesoModificado(id));
    }

    public record Seleccion(Integer principal, Set<Integer> adicionales) {
        public static Seleccion de(UsuarioForm datos) {
            return new Seleccion(datos.getIdEspecialidad(), Set.copyOf(datos.getAdicionales()));
        }

        private static Seleccion de(psicologo perfil) {
            return new Seleccion(perfil.getEspecialidad().getIdEspecialidad(),
                    perfil.getAdicionales().stream().map(especialidad::getIdEspecialidad).collect(Collectors.toSet()));
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardar(Integer actor, UsuarioForm datos, Seleccion anterior) {
        var activos = bloquearAdministradores(actor);
        Integer id = datos.getIdUsuario();
        var cuenta = id == null ? new usuario() : bloquearCuenta(id);
        if (id != null && datos.isActivo() != cuenta.isActivo()) {
            throw new IllegalArgumentException("El estado se modifica desde Cuentas. Vuelve a abrir el formulario.");
        }
        var pacienteActual = id == null ? null : pacientes.findConBloqueoByUsuario_IdUsuario(id).orElse(null);
        var profesional = id == null ? null : profesionales.findConBloqueoByUsuario_IdUsuario(id).orElse(null);

        if (id != null && !datos.getRol().equals(cuenta.getRol())) {
            protegerUltimo(activos, id);
            eventos.publishEvent(new SesionesUsuario.AccesoModificado(id));
            comprobarCitas(pacienteActual, profesional);
        }

        boolean esPaciente = "PACIENTE".equals(datos.getRol());
        boolean esProfesional = "PSICOLOGO".equals(datos.getRol());
        if (esPaciente && pacienteActual == null) {
            pacienteActual = new paciente();
        }
        if (esProfesional && profesional != null && !Seleccion.de(profesional).equals(anterior)) {
            throw new IllegalStateException("Las especialidades cambiaron. Vuelve a abrir el perfil antes de guardar.");
        }
        if (esProfesional && profesional == null) {
            profesional = new psicologo();
        }
        if (pacienteActual != null) {
            var otro = pacientes.findByCorreoIgnoreCase(datos.getCorreo()).orElse(null);
            if (otro != null && !otro.getIdPaciente().equals(pacienteActual.getIdPaciente())) {
                throw new IllegalArgumentException("El correo ya pertenece a otro paciente.");
            }
        }
        if (esProfesional) {
            var principal = especialidades.findById(datos.getIdEspecialidad()).filter(especialidad::isActivo)
                    .orElseThrow(() -> new IllegalArgumentException("Selecciona una especialidad activa."));
            String numero = opcional(datos.getNumeroColegiado());
            if (numero != null) {
                var otro = profesionales.findByNumeroColegiadoIgnoreCase(numero).orElse(null);
                if (otro != null && !otro.getIdPsicologo().equals(profesional.getIdPsicologo())) {
                    throw new IllegalArgumentException("El número de colegiado ya está registrado.");
                }
            }
            var ids = datos.getAdicionales();
            if (ids == null || ids.contains(null) || ids.contains(datos.getIdEspecialidad())) {
                throw new IllegalArgumentException("La especialidad principal no se puede repetir como adicional.");
            }
            var adicionales = especialidades.findAllById(ids);
            if (adicionales.size() != ids.size() || adicionales.stream().anyMatch(e -> !e.isActivo())) {
                throw new IllegalArgumentException("Selecciona únicamente especialidades adicionales activas.");
            }
            profesional.getAdicionales().clear();
            profesional.getAdicionales().addAll(adicionales);
            profesional.setEspecialidad(principal);
            profesional.setNumeroColegiado(numero);
            profesional.setDescripcion(opcional(datos.getDescripcion()));
            profesional.setTelefono(opcional(datos.getTelefonoProfesional()));
        }
        cuenta.setNombre(datos.getNombre().strip());
        cuenta.setApellidos(datos.getApellidos().strip());
        cuenta.setCorreo(datos.getCorreo());
        cuenta.setRol(datos.getRol());
        cuenta.setActivo(datos.isActivo());
        cuentas.guardar(cuenta, datos.getContrasena());

        // Conservar las referencias de citas anteriores aunque cambie el rol.
        if (pacienteActual != null) {
            pacienteActual.setUsuario(cuenta);
            pacienteActual.setNombre(cuenta.getNombre());
            pacienteActual.setApellidos(cuenta.getApellidos());
            pacienteActual.setCorreo(cuenta.getCorreo());
            pacienteActual.setActivo(esPaciente && cuenta.isActivo());
            if (esPaciente) {
                pacienteActual.setTelefono(datos.getTelefono().strip());
            }
            pacientes.save(pacienteActual);
        }
        if (profesional != null) {
            profesional.setUsuario(cuenta);
            profesional.setActivo(esProfesional && cuenta.isActivo());
            profesionales.save(profesional);
        }
    }

    private void comprobarCitas(paciente pacienteActual, psicologo profesional) {
        var ahora = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        // Incluir las sesiones que empezaron antes de medianoche.
        var desde = ahora.toLocalDate().minusDays(1);
        if (pacienteActual != null) {
            verificar(citas.findByIdPacienteAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(
                    pacienteActual.getIdPaciente(), desde), ahora);
        }
        if (profesional != null) {
            verificar(citas.findByIdPsicologoAndFechaGreaterThanEqual(
                    profesional.getIdPsicologo(), desde), ahora);
        }
    }

    private void verificar(List<cita> registros, LocalDateTime ahora) {
        for (var registro : registros) {
            var sesion = atencion.evaluar(registro, ahora);
            if (sesion.pendiente() && !sesion.permiteCierre()) {
                throw new IllegalArgumentException("Resuelve las citas futuras o en curso antes de cambiar el rol o desactivar la cuenta.");
            }
        }
    }

    private String opcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }
}
