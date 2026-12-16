
package com.psicocitas.repository;

import com.psicocitas.domain.cita;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.data.domain.Pageable;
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

    record Totales(long total, long realizadas, long pendientes, long canceladas) {}

    @Query("""
            select count(c),
                   count(case when c.estado = 'COMPLETADA' then 1 end),
                   count(case when c.estado in ('PROGRAMADA', 'CONFIRMADA', 'REPROGRAMADA') then 1 end),
                   count(case when c.estado = 'CANCELADA' then 1 end)
            from cita c
            """)
    Totales totalesPanel();

    record FilaReporte(LocalDate fecha, LocalTime hora, String paciente, String profesional, String estado) {}

    @Query("""
            select c.fecha, c.hora, concat(p.nombre, ' ', p.apellidos),
                   concat(u.nombre, ' ', u.apellidos), c.estado
            from cita c join c.paciente p join c.psicologo.usuario u
            where (:inicio is null or c.fecha >= :inicio)
              and (:fin is null or c.fecha <= :fin)
              and (:idPsicologo is null or c.idPsicologo = :idPsicologo)
              and (:estado is null or c.estado = :estado)
            order by c.fecha desc, c.hora desc, c.idCita desc
            """)
    List<FilaReporte> consultarReporte(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin,
            @Param("idPsicologo") Integer idPsicologo, @Param("estado") String estado);

    record CitaReciente(LocalDate fecha, String paciente, String profesional, String estado) {}

    // La fecha de la sesión puede cambiar sin que cambie el orden de registro.
    @Query("""
            select c.fecha, concat(p.nombre, ' ', p.apellidos),
                   concat(u.nombre, ' ', u.apellidos), c.estado
            from cita c join c.paciente p join c.psicologo.usuario u
            left join transaccionCita t on t.idCita = c.idCita and t.tipoOperacion = 'RESERVACION'
            group by c.idCita, c.fecha, p.nombre, p.apellidos, u.nombre, u.apellidos, c.estado
            order by max(t.fechaOperacion) desc nulls last, c.idCita desc
            """)
    List<CitaReciente> ultimasRegistradas(Pageable limite);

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

    @EntityGraph(attributePaths = {"psicologo.usuario", "psicologo.especialidad"})
    @Query("""
            SELECT c FROM cita c
            WHERE c.idPaciente = :idPaciente AND c.estado IN :estados
              AND (c.fecha > :hoy OR (c.fecha = :hoy AND c.hora > :ahora))
            ORDER BY c.fecha, c.hora, c.idCita
            """)
    List<cita> consultarProximas(@Param("idPaciente") Integer idPaciente,
            @Param("estados") Set<String> estados, @Param("hoy") LocalDate hoy,
            @Param("ahora") LocalTime ahora);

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
