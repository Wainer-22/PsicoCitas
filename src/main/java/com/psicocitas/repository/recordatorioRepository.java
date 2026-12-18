package com.psicocitas.repository;

import com.psicocitas.domain.recordatorio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface recordatorioRepository extends JpaRepository<recordatorio, Integer> {

    @EntityGraph(attributePaths = "cita")
    List<recordatorio> findByCita_IdPacienteOrderByFechaCitaDescCanalAsc(Integer idPaciente);

    List<recordatorio> findByCita_IdCita(Integer idCita);

    @Query("""
        SELECT r FROM recordatorio r
        WHERE r.cita.idPaciente = :paciente AND r.fechaCita <= :ahora
          AND r.estado IN ('PENDIENTE', 'ERROR')
        """)
    List<recordatorio> buscarVencidos(@Param("paciente") Integer idPaciente,
            @Param("ahora") LocalDateTime ahora);

    Optional<recordatorio> findByIdRecordatorioAndCita_IdPaciente(Integer idRecordatorio, Integer idPaciente);

    @Query("""
        SELECT DISTINCT c.idPaciente FROM cita c
        WHERE (c.fecha >= :hoy AND c.estado IN ('PROGRAMADA','CONFIRMADA','REPROGRAMADA'))
           OR EXISTS (SELECT r FROM recordatorio r WHERE r.cita = c AND r.estado IN ('PENDIENTE','ERROR'))
        """)
    List<Integer> pacientesPorRevisar(@Param("hoy") LocalDate hoy);
}
