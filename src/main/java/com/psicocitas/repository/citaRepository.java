
package com.psicocitas.repository;

import com.psicocitas.domain.cita;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface citaRepository
        extends JpaRepository<cita, Integer> {

    List<cita> findByIdPsicologoAndFechaGreaterThanEqual(Integer idPsicologo, LocalDate fecha);

    long countByIdPsicologoAndEstado(Integer idPsicologo, String estado);

    long countByIdPsicologoAndEstadoInAndFechaAfter(Integer idPsicologo, Set<String> estados, LocalDate fecha);

    long countByIdPsicologoAndEstadoInAndFechaBefore(Integer idPsicologo, Set<String> estados, LocalDate fecha);

    @EntityGraph(attributePaths = "paciente")
    List<cita> findByIdPsicologoAndFechaAndEstadoNotOrderByHoraAsc(
            Integer idPsicologo, LocalDate fecha, String estado);

    @EntityGraph(attributePaths = "paciente")
    List<cita> findByIdPsicologoOrderByFechaDescHoraDesc(Integer idPsicologo);

    @EntityGraph(attributePaths = {"paciente", "psicologo.usuario"})
    Optional<cita> findByIdCitaAndIdPsicologoAndEstado(Integer idCita, Integer idPsicologo, String estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<cita> findByIdCitaAndIdPsicologo(Integer idCita, Integer idPsicologo);

    @EntityGraph(attributePaths = "paciente")
    List<cita> findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAscIdCitaAsc(
            Integer idPsicologo, LocalDate inicio, LocalDate fin);

    List<cita> findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(
            Integer idPsicologo,
            LocalDate fechaInicio,
            LocalDate fechaFin
    );

    @EntityGraph(attributePaths = {"psicologo.usuario", "psicologo.especialidad"})
    List<cita> findByIdPacienteOrderByFechaDescHoraDesc(
            Integer idPaciente
    );

    @EntityGraph(attributePaths = {"psicologo.usuario"})
    @Query("""
            SELECT c FROM cita c
            WHERE c.idPaciente = :idPaciente
              AND (:inicio IS NULL OR c.fecha >= :inicio)
              AND (:fin IS NULL OR c.fecha <= :fin)
            ORDER BY c.fecha DESC, c.hora DESC, c.idCita DESC
            """)
    List<cita> consultarHistorial(@Param("idPaciente") Integer idPaciente,
            @Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    List<cita> findByIdPacienteAndFechaGreaterThanEqualOrderByFechaAscHoraAsc(
            Integer idPaciente,
            LocalDate fecha
    );

    List<cita> findByIdPsicologoAndFecha(
            Integer idPsicologo,
            LocalDate fecha
    );

    Optional<cita> findByIdCitaAndIdPaciente(
            Integer idCita,
            Integer idPaciente
    );

    List<cita> findByIdPacienteAndFecha(
            Integer idPaciente,
            LocalDate fecha
    );
}
