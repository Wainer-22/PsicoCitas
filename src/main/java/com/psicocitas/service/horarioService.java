package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.horario;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.horarioRepository;
import com.psicocitas.repository.pacienteRepository;
import com.psicocitas.repository.psicologoRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class horarioService {

    private final Mensajes textos;

    public static final List<String> DIAS = List.of("Lunes", "Martes", "Miércoles",
            "Jueves", "Viernes", "Sábado", "Domingo");
    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private final horarioRepository horarios;
    private final citaRepository citas;
    private final psicologoRepository profesionales;
    private final pacienteRepository pacientes;
    private final atencionService atenciones;
    private final reservaService reservas;

    public record Franja(String dia, boolean activo, LocalTime inicio, LocalTime fin) {}
    public record Semana(int duracion, List<Franja> franjas) {
        public Semana {
            franjas = List.copyOf(franjas);
        }

        public List<Franja> delDia(String dia) {
            return franjas.stream().filter(f -> dia.equals(f.dia()))
                    .sorted(Comparator.comparing(Franja::inicio)).toList();
        }
    }

    public record Conflicto(Integer id, Integer idPaciente, String paciente, LocalDateTime inicio,
            String estado, String motivo) {}
    public record Revision(Integer profesional, Semana original, Semana propuesta, List<Conflicto> conflictos) {}

    public List<horario> getHorarios(Integer idPsicologo) {
        return horarios.findByIdPsicologoOrderByIdHorarioAsc(idPsicologo);
    }

    public List<horario> getHorariosActivos(Integer idPsicologo) {
        var existentes = getHorarios(idPsicologo);
        return DIAS.stream().flatMap(dia -> existentes.stream()
                .filter(h -> dia.equalsIgnoreCase(h.getDiaSemana()) && h.isActivo())
                .filter(h -> h.getHoraInicio() != null && h.getHoraFin() != null
                        && h.getHoraInicio().isBefore(h.getHoraFin()))
                .sorted(Comparator.comparing(horario::getHoraInicio))).toList();
    }

    public Semana consultar(Integer idUsuario) {
        return semana(getHorarios(atenciones.profesional(idUsuario).getIdPsicologo()));
    }

    private Semana semana(List<horario> existentes) {
        var franjas = new ArrayList<Franja>();
        for (String dia : DIAS) {
            var filas = existentes.stream().filter(h -> dia.equalsIgnoreCase(h.getDiaSemana())).toList();
            var inicio = LocalTime.of(9, 0);
            var fin = LocalTime.of(dia.equals("Viernes") ? 14 : 18, 0);
            if (filas.isEmpty()) {
                franjas.add(new Franja(dia, DIAS.indexOf(dia) < 5, inicio, fin));
            }
            for (var h : filas) {
                franjas.add(new Franja(dia, h.isActivo(), h.getHoraInicio() == null ? inicio : h.getHoraInicio(),
                        h.getHoraFin() == null ? fin : h.getHoraFin()));
            }
        }
        return new Semana(existentes.isEmpty() ? 50 : existentes.getFirst().getDuracionSesion(), franjas);
    }

    private void validar(Semana semana) {
        if (!Set.of(30, 45, 50, 60).contains(semana.duracion())
                || semana.franjas().stream().anyMatch(f -> !DIAS.contains(f.dia()))) {
            throw new IllegalArgumentException(textos.get("mensaje.revisaLosDiasYLaDuracion"));
        }
        for (String dia : DIAS) {
            var franjas = semana.delDia(dia);
            if (franjas.isEmpty()) {
                throw new IllegalArgumentException(textos.get("mensaje.faltaElHorarioDelDia") + " " + textos.etiqueta(dia) + ".");
            }
            int finAnterior = -1;
            int siguienteInicio = 0;
            for (var f : franjas) {
                if (f.activo() != franjas.getFirst().activo() || f.inicio().getSecond() != 0
                        || f.fin().getSecond() != 0 || f.inicio().getNano() != 0 || f.fin().getNano() != 0) {
                    throw new IllegalArgumentException(textos.etiqueta(dia) + " " + textos.get("mensaje.revisaLosIntervalosDelDia"));
                }
                int inicio = f.inicio().toSecondOfDay() / 60;
                int fin = f.fin().toSecondOfDay() / 60;
                if (inicio >= fin) {
                    throw new IllegalArgumentException(textos.etiqueta(dia) + " " + textos.get("mensaje.laHoraDeFinDebeSer"));
                }
                if (inicio < finAnterior) {
                    throw new IllegalArgumentException(textos.etiqueta(dia) + " " + textos.get("mensaje.losIntervalosSeSuperponen"));
                }
                if (f.activo()) {
                    if (fin - inicio < semana.duracion()) {
                        throw new IllegalArgumentException(textos.etiqueta(dia) + " " + textos.get("mensaje.elIntervaloDebeAdmitirUnaSesion"));
                    }
                    if (inicio < siguienteInicio) {
                        throw new IllegalArgumentException(textos.etiqueta(dia) + " " + textos.get("mensaje.deja10MinutosEntreSesiones"));
                    }
                    int paso = semana.duracion() + 10;
                    int sesiones = (fin - inicio + 10) / paso;
                    siguienteInicio = inicio + sesiones * paso;
                }
                finAnterior = fin;
            }
        }
    }

    private String incompatibilidad(cita c, Semana propuesta) {
        var dia = DIAS.get(c.getFecha().getDayOfWeek().getValue() - 1);
        var franjas = propuesta.delDia(dia);
        if (!franjas.getFirst().activo()) {
            return "Día desactivado";
        }
        int duracion = reservas.duracionDe(c);
        if (duracion != propuesta.duracion()) {
            return "Cambio de duración de la sesión";
        }
        for (var f : franjas) {
            long minutos = Duration.between(f.inicio(), c.getHora()).toMinutes();
            if (!c.getHora().isBefore(f.inicio()) && Duration.between(c.getHora(), f.fin()).toMinutes() >= duracion
                    && minutos % (duracion + 10) == 0) {
                return null;
            }
        }
        return "Fuera de los nuevos turnos";
    }

    // Sin confirmación, cualquier conflicto deja intactos el horario y las citas.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Revision guardarHorarios(Integer idUsuario, Semana propuesta, Revision aprobada) {
        validar(propuesta);
        var id = atenciones.profesional(idUsuario).getIdPsicologo();
        if (aprobada != null) {
            if (!id.equals(aprobada.profesional()) || !propuesta.equals(aprobada.propuesta())) {
                throw new IllegalArgumentException(textos.get("mensaje.laPropuestaCambioVuelveARevisar"));
            }
            // Mismo orden que en reservas y bloqueos. Orden estable para varios pacientes.
            aprobada.conflictos().stream().map(Conflicto::idPaciente).distinct().sorted()
                    .forEach(p -> pacientes.buscarConBloqueo(p).orElseThrow());
        }
        profesionales.buscarConBloqueo(id).orElseThrow();
        var existentes = getHorarios(id);
        var ahora = LocalDateTime.now(ZONA);
        var futuras = citas.findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(
                id, ahora.toLocalDate(), LocalDate.of(9999, 12, 31));
        var conflictos = new ArrayList<Conflicto>();
        var afectadas = new ArrayList<cita>();
        for (var c : futuras) {
            if (!pacienteService.esProxima(c, ahora)) {
                continue;
            }
            var motivo = incompatibilidad(c, propuesta);
            if (motivo != null) {
                var paciente = c.getPaciente();
                conflictos.add(new Conflicto(c.getIdCita(), c.getIdPaciente(),
                        paciente.getNombre() + " " + paciente.getApellidos(), c.getFecha().atTime(c.getHora()),
                        c.getEstado(), motivo));
                afectadas.add(c);
            }
        }
        var revision = new Revision(id, semana(existentes), propuesta, List.copyOf(conflictos));
        if (aprobada == null && !conflictos.isEmpty()) {
            return revision;
        }
        if (aprobada != null && !aprobada.equals(revision)) {
            throw new IllegalArgumentException(textos.get("mensaje.elHorarioOLasCitasCambiaron"));
        }
        for (var c : afectadas) {
            if (!pacienteService.esProxima(c, LocalDateTime.now(ZONA))) {
                throw new IllegalArgumentException(textos.get("mensaje.unaSesionYaComenzoNoSe"));
            }
            reservas.registrarCancelacion(idUsuario, c.getPaciente(), c,
                    "Cancelación por cambio de horario del profesional", null);
        }
        guardarFranjas(id, existentes, propuesta);
        return revision;
    }

    private void guardarFranjas(Integer id, List<horario> existentes, Semana propuesta) {
        for (String dia : DIAS) {
            var anteriores = existentes.stream().filter(h -> dia.equalsIgnoreCase(h.getDiaSemana())).toList();
            var nuevas = propuesta.delDia(dia);
            for (int i = 0; i < nuevas.size(); i++) {
                var f = nuevas.get(i);
                var h = i < anteriores.size() ? anteriores.get(i) : new horario();
                h.setIdPsicologo(id);
                h.setDiaSemana(dia);
                h.setActivo(f.activo());
                h.setHoraInicio(f.inicio());
                h.setHoraFin(f.fin());
                h.setDuracionSesion(propuesta.duracion());
                horarios.save(h);
            }
            if (anteriores.size() > nuevas.size()) {
                horarios.deleteAll(anteriores.subList(nuevas.size(), anteriores.size()));
            }
        }
    }
}
