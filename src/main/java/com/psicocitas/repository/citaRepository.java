
package com.psicocitas.repository;

import com.psicocitas.domain.cita;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface citaRepository
        extends JpaRepository<cita, Integer> {

    List<cita> findByIdPsicologoAndFechaBetweenOrderByFechaAscHoraAsc(
            Integer idPsicologo,
            LocalDate fechaInicio,
            LocalDate fechaFin
    );

    @EntityGraph(attributePaths = {"psicologo.usuario", "psicologo.especialidad"})
    List<cita> findByIdPacienteOrderByFechaDescHoraDesc(
            Integer idPaciente
    );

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
