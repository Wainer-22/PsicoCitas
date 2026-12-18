package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.repository.bloqueoFechaRepository;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.horarioRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class agendaService {

    private static final Locale IDIOMA = Locale.forLanguageTag("es-CR");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("d MMM yyyy", IDIOMA);
    private final atencionService atenciones;
    private final reservaService reservas;
    private final citaRepository citas;
    private final horarioRepository horarios;
    private final bloqueoFechaRepository bloqueos;

    public enum Estado {
        DISPONIBLE("Disponible"), PROGRAMADA("Programada"), CONFIRMADA("Confirmada"),
        REPROGRAMADA("Reprogramada"), CURSO("En curso"), PENDIENTE("Pendiente de cierre"),
        COMPLETADA("Realizada"), INASISTENCIA("Inasistencia"), CANCELADA("Cancelada"),
        BLOQUEADO("Bloqueado"), INACTIVO("Sin atención");

        public final String texto;
        Estado(String texto) { this.texto = texto; }
    }

    public record Turno(LocalTime hora, LocalTime fin, int minutos, Estado estado,
            cita actual, String nombre, String abreviado) {}

    public record Dia(LocalDate fecha, String bloqueo, boolean atiende, int libres,
            Map<LocalTime, List<Turno>> filas, List<Turno> sesiones, List<Turno> visibles) {}

    public record Agenda(String nombre, String vista, LocalDate fecha, LocalDate hoy, String titulo,
            LocalDate anterior, LocalDate siguiente, List<Dia> dias, Set<LocalTime> horas) {}

    @Transactional(readOnly = true)
    public Agenda consultar(Integer idUsuario, String vista, LocalDate fecha) {
        var perfil = atenciones.profesional(idUsuario);
        var usuario = perfil.getUsuario();
        var ahora = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        var hoy = ahora.toLocalDate();
        if (fecha == null) fecha = hoy;
        LocalDate inicio = fecha, fin = fecha;
        LocalDate anterior, siguiente;
        var idioma = org.springframework.context.i18n.LocaleContextHolder.getLocale();
        String titulo;
        switch (vista) {
            case "semana" -> {
                inicio = fecha.with(DayOfWeek.MONDAY);
                fin = inicio.plusDays(6);
                anterior = fecha.minusWeeks(1);
                siguiente = fecha.plusWeeks(1);
                titulo = inicio.format(FECHA.withLocale(idioma)) + " – " + fin.format(FECHA.withLocale(idioma));
            }
            case "mes" -> {
                inicio = fecha.withDayOfMonth(1);
                fin = fecha.withDayOfMonth(fecha.lengthOfMonth());
                anterior = fecha.minusMonths(1);
                siguiente = fecha.plusMonths(1);
                titulo = fecha.format(DateTimeFormatter.ofPattern("MMMM yyyy", idioma));
            }
            default -> {
                vista = "dia";
                anterior = fecha.minusDays(1);
                siguiente = fecha.plusDays(1);
                titulo = fecha.format(DateTimeFormatter.ofPattern("en".equals(idioma.getLanguage())
                        ? "EEEE d MMMM yyyy" : "EEEE d 'de' MMMM yyyy", idioma));
            }
        }

        var id = perfil.getIdPsicologo();
        var franjas = horarios.findByIdPsicologoOrderByIdHorarioAsc(id);
        var ausencias = bloqueos.enPeriodo(id, inicio, fin);
        var porDia = citas.findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAscIdCitaAsc(id, inicio, fin)
                .stream().collect(Collectors.groupingBy(cita::getFecha));
        var dias = new ArrayList<Dia>();
        var horas = new TreeSet<LocalTime>();
        for (var dia : inicio.datesUntil(fin.plusDays(1)).toList()) {
            String semana = dia.getDayOfWeek().getDisplayName(TextStyle.FULL, IDIOMA);
            boolean atiende = franjas.stream().anyMatch(h -> h.isActivo() && semana.equalsIgnoreCase(h.getDiaSemana()));
            String bloqueo = ausencias.stream().filter(b -> b.incluye(dia))
                    .map(b -> b.getMotivo()).findFirst().orElse(null);
            var delDia = porDia.getOrDefault(dia, List.of());
            int habitual = reservas.obtenerDuracion(franjas, semana);
            var sesiones = delDia.stream().map(c -> turno(c, ahora, habitual)).toList();
            // Una cancelación y un nuevo turno pueden compartir la misma hora.
            var filas = new TreeMap<LocalTime, List<Turno>>();
            sesiones.forEach(s -> filas.computeIfAbsent(s.hora(), k -> new ArrayList<>()).add(s));
            var libres = bloqueo == null ? reservas.turnos(dia, franjas, delDia, ahora)
                    : Map.<LocalTime, Integer>of();
            libres.forEach((hora, minutos) -> filas.computeIfAbsent(hora, k -> new ArrayList<>())
                    .add(new Turno(hora, hora.plusMinutes(minutos), minutos, Estado.DISPONIBLE, null, null, null)));
            horas.addAll(filas.keySet());
            var visibles = "mes".equals(vista) ? sesiones.stream().limit(2).toList() : sesiones;
            dias.add(new Dia(dia, bloqueo, atiende, libres.size(), filas, sesiones, visibles));
        }
        return new Agenda(usuario.getNombre() + " " + usuario.getApellidos(), vista, fecha, hoy,
                titulo, anterior, siguiente, dias, horas);
    }

    private Turno turno(cita c, LocalDateTime ahora, int habitual) {
        int minutos = c.getDuracionSesion() == null ? habitual : c.getDuracionSesion();
        var sesion = atenciones.evaluar(c, ahora, minutos);
        var estado = Estado.valueOf(c.getEstado());
        if (sesion.permiteCierre()) estado = Estado.PENDIENTE;
        else if (sesion.pendiente() && !ahora.isBefore(c.getFecha().atTime(c.getHora()))) estado = Estado.CURSO;
        var paciente = c.getPaciente();
        String nombre = paciente.getNombre().strip();
        String apellidos = paciente.getApellidos().strip();
        String corto = nombre.split(" ")[0] + (apellidos.isEmpty() ? "" : " " + apellidos.charAt(0) + ".");
        return new Turno(c.getHora(), sesion.fin().toLocalTime(), minutos, estado, c,
                nombre + " " + apellidos, corto);
    }
}
