package com.psicocitas.service;

import com.psicocitas.domain.*;
import com.psicocitas.form.UsuarioForm;
import com.psicocitas.repository.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class administradorService {

    private final usuarioService cuentas;
    private final usuarioRepository usuarios;
    private final pacienteRepository pacientes;
    private final psicologoRepository profesionales;
    private final especialidadRepository especialidades;
    private final citaRepository citas;
    private final atencionService atencion;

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
            datos.setIdEspecialidad(p.getEspecialidad().getIdEspecialidad());
            datos.setNumeroColegiado(p.getNumeroColegiado());
            datos.setDescripcion(p.getDescripcion());
            datos.setTelefonoProfesional(p.getTelefono());
        });
        return datos;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardar(UsuarioForm datos) {
        Integer id = datos.getIdUsuario();
        var cuenta = id == null ? new usuario() : usuarios.findConBloqueoByIdUsuario(id)
                .orElseThrow(() -> new IllegalArgumentException("La cuenta ya no existe."));
        var pacienteActual = id == null ? null : pacientes.findConBloqueoByUsuario_IdUsuario(id).orElse(null);
        var profesional = id == null ? null : profesionales.findConBloqueoByUsuario_IdUsuario(id).orElse(null);

        if (id != null && (!datos.getRol().equals(cuenta.getRol()) || (cuenta.isActivo() && !datos.isActivo()))) {
            comprobarCitas(pacienteActual, profesional);
        }

        boolean esPaciente = "PACIENTE".equals(datos.getRol());
        boolean esProfesional = "PSICOLOGO".equals(datos.getRol());
        if (esPaciente && pacienteActual == null) {
            pacienteActual = new paciente();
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
