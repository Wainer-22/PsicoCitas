package com.psicocitas.config;

import com.psicocitas.domain.usuario;
import com.psicocitas.domain.psicologo;
import com.psicocitas.domain.especialidad;
import com.psicocitas.domain.estadoCita;
import com.psicocitas.repository.usuarioRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.especialidadRepository;
import com.psicocitas.repository.estadoCitaRepository;
import com.psicocitas.service.usuarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Component
@Profile("demo")
@RequiredArgsConstructor
public class DatosIniciales implements CommandLineRunner {

    private final usuarioRepository usuarioRepository;
    private final psicologoRepository psicologoRepository;
    private final especialidadRepository especialidadRepository;
    private final estadoCitaRepository estadoCitaRepository;
    private final usuarioService usuarioService;

    @Override
    @Transactional
    public void run(String... args) {

        crearEstado("PROGRAMADA");
        crearEstado("CONFIRMADA");
        crearEstado("COMPLETADA");
        crearEstado("CANCELADA");
        crearEstado("REPROGRAMADA");

        crearEspecialidad("Psicologia clinica");

        crearPsicologo(
            "Valentina", "Ruiz",
            "valentina@example.com",
            "Ansiedad y gestion emocional"
        );

        crearPsicologo(
            "Mateo", "Castillo",
            "mateo@example.com",
            "Terapia cognitivo-conductual"
        );

        crearPsicologo(
            "Lucia", "Herrera",
            "lucia@example.com",
            "Autoestima y relaciones"
        );
    }

    private especialidad crearEspecialidad(String nombre) {

        return especialidadRepository.findAll()
            .stream()
            .filter(e -> e.getNombre().equalsIgnoreCase(nombre))
            .findFirst()
            .orElseGet(() -> {
                especialidad nueva = new especialidad();
                nueva.setNombre(nombre);
                nueva.setActivo(true);
                return especialidadRepository.save(nueva);
            });
    }

    private void crearEstado(String nombre) {

        if (estadoCitaRepository.findByNombre(nombre).isEmpty()) {
            estadoCita estado = new estadoCita();
            estado.setNombre(nombre);
            estadoCitaRepository.save(estado);
        }
    }

    private void crearPsicologo(
            String nombre,
            String apellidos,
            String correo,
            String nombreEspecialidad) {

        especialidad esp = crearEspecialidad(nombreEspecialidad);

        usuario cuenta = usuarioRepository
            .findByCorreoIgnoreCase(correo)
            .orElseGet(() -> {

                usuario nuevo = new usuario();

                nuevo.setNombre(nombre);
                nuevo.setApellidos(apellidos);
                nuevo.setCorreo(correo);
                nuevo.setRol("PSICOLOGO");
                nuevo.setActivo(true);

                usuarioService.guardar(nuevo, "CalmaDemo2026!");

                return nuevo;
            });

        if (!"PSICOLOGO".equals(cuenta.getRol())) {
            throw new IllegalStateException(
                "La cuenta de prueba tiene un rol incorrecto"
            );
        }

        if (psicologoRepository
                .findByUsuario_IdUsuario(cuenta.getIdUsuario())
                .isEmpty()) {

            psicologo profesional = new psicologo();

            profesional.setUsuario(cuenta);
            profesional.setEspecialidad(esp);
            profesional.setActivo(true);

            psicologoRepository.save(profesional);
        }
    }
}