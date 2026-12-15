package com.psicocitas.repository;

import com.psicocitas.domain.bloqueoFecha;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface bloqueoFechaRepository extends JpaRepository<bloqueoFecha, Integer> {

    List<bloqueoFecha> findByProfesional_IdPsicologoOrderByFechaInicioDesc(Integer idPsicologo);

    Optional<bloqueoFecha> findByIdBloqueoAndProfesional_IdPsicologo(Integer idBloqueo, Integer idPsicologo);

    @Query("""
            select b from bloqueoFecha b where b.profesional.idPsicologo = :id
            and b.fechaInicio <= :fin and b.fechaFin >= :inicio order by b.fechaInicio
            """)
    List<bloqueoFecha> enPeriodo(@Param("id") Integer idPsicologo,
            @Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);
}
