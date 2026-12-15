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
import com.psicocitas.domain.horario;
import com.psicocitas.repository.horarioRepository;
import java.time.LocalTime;

@Component
@Profile("demo")
@RequiredArgsConstructor
public class DatosIniciales implements CommandLineRunner {

    private final usuarioRepository usuarioRepository;
    private final psicologoRepository psicologoRepository;
    private final especialidadRepository especialidadRepository;
    private final estadoCitaRepository estadoCitaRepository;
    private final usuarioService usuarioService;
    private final horarioRepository horarioRepository;

    @Override
    @Transactional
    public void run(String... args) {

        crearEstado("PROGRAMADA");
        crearEstado("CONFIRMADA");
        crearEstado("COMPLETADA");
        crearEstado("INASISTENCIA");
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

        psicologoRepository.findByActivoTrue()
                .forEach(p -> crearHorarios(p.getIdPsicologo()));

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

    private void crearHorarios(Integer idPsicologo) {

        String[] dias = {
            "Lunes",
            "Martes",
            "Miércoles",
            "Jueves",
            "Viernes",
            "Sábado",
            "Domingo"
        };

        var horariosExistentes = horarioRepository
                .findByIdPsicologoOrderByIdHorarioAsc(idPsicologo);

        for (int i = 0; i < dias.length; i++) {

            String dia = dias[i];

            boolean existe = horariosExistentes.stream()
                    .anyMatch(h -> dia.equalsIgnoreCase(h.getDiaSemana()));

            if (existe) {
                continue;
            }

            horario nuevo = new horario();

            nuevo.setIdPsicologo(idPsicologo);
            nuevo.setDiaSemana(dia);
            nuevo.setActivo(i < 5);
            nuevo.setDuracionSesion(50);

            nuevo.setHoraInicio(LocalTime.of(9, 0));

            if (i == 4) {
                nuevo.setHoraFin(LocalTime.of(14, 0));
            } else {
                nuevo.setHoraFin(LocalTime.of(18, 0));
            }

            horarioRepository.save(nuevo);
        }
    }

}