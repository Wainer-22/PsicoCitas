package com.psicocitas.service;

import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.citaRepository.FilaReporte;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.psicologoRepository.ProfesionalReporte;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class reporteService {

    private final citaRepository citas;
    private final psicologoRepository profesionales;

    @Getter
    @Setter
    public static class Filtros {
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate inicio;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate fin;
        private Integer idPsicologo;
        private String estado;
    }

    public record Estado(String codigo, String nombre, String plural) {}

    public static final List<Estado> ESTADOS = List.of(
            new Estado("COMPLETADA", "Realizada", "Realizadas"),
            new Estado("CONFIRMADA", "Confirmada", "Confirmadas"),
            new Estado("CANCELADA", "Cancelada", "Canceladas"),
            new Estado("PROGRAMADA", "Programada", "Programadas"),
            new Estado("REPROGRAMADA", "Reprogramada", "Reprogramadas"),
            new Estado("INASISTENCIA", "Inasistencia", "Inasistencias"));

    public record Reporte(LocalDateTime generado, String profesional, String estado,
            Map<String, Integer> totales, List<FilaReporte> filas) {}

    @Transactional(readOnly = true)
    public List<ProfesionalReporte> getProfesionales() {
        return profesionales.paraReporte();
    }

    @Transactional(readOnly = true)
    public Reporte generar(Filtros filtros, List<ProfesionalReporte> opciones) {
        var inicio = filtros.getInicio();
        var fin = filtros.getFin();
        if (inicio != null && fin != null && inicio.isAfter(fin)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        }
        var id = filtros.getIdPsicologo();
        String nombre = id == null ? "Todos los profesionales" : opciones.stream()
                .filter(p -> p.id().equals(id)).map(ProfesionalReporte::nombre).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Selecciona un profesional del listado."));
        var codigo = filtros.getEstado();
        if (codigo != null && codigo.isEmpty()) {
            codigo = null;
        }
        String estado = codigo == null ? "Todos los estados" : ESTADOS.stream()
                .filter(e -> e.codigo().equals(filtros.getEstado())).map(Estado::nombre).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Selecciona un estado del listado."));

        var filas = citas.consultarReporte(inicio, fin, id, codigo);
        var totales = new LinkedHashMap<String, Integer>();
        ESTADOS.forEach(e -> totales.put(e.codigo(), 0));
        filas.forEach(f -> totales.merge(f.estado(), 1, Integer::sum));
        return new Reporte(LocalDateTime.now(ZoneId.of("America/Costa_Rica")), nombre, estado, totales, filas);
    }
}
