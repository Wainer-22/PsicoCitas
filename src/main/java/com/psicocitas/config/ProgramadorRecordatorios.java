package com.psicocitas.config;

import com.psicocitas.repository.recordatorioRepository;
import com.psicocitas.service.recordatorioService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class ProgramadorRecordatorios {

    private final recordatorioRepository recordatorios;
    private final recordatorioService servicio;

    @Scheduled(fixedDelayString = "${psicocitas.recordatorios.intervalo-ms:60000}")
    public void revisar() {
        var ahora = LocalDateTime.now(recordatorioService.ZONA);
        for (var id : recordatorios.pacientesPorRevisar(ahora.toLocalDate())) {
            try {
                servicio.procesar(id, ahora);
            } catch (RuntimeException e) {
                log.warn("No se pudo procesar un grupo de recordatorios. Se revisará en el próximo ciclo. {}",
                        e.getClass().getSimpleName());
            }
        }
    }
}
