package com.psicocitas.repository;

import com.psicocitas.domain.notaClinica;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface notaClinicaRepository extends JpaRepository<notaClinica, Integer> {

    interface SesionRealizada {
        Integer getIdCita();
        String getPaciente();
        LocalDate getFecha();
        LocalTime getHora();
        Boolean getConNota();
    }

    // El listado no recupera el texto clínico.
    @Query("""
            select c.idCita as idCita, concat(p.nombre, ' ', p.apellidos) as paciente,
                   c.fecha as fecha, c.hora as hora,
                   case when n.idNota is null then false else true end as conNota
            from cita c join c.paciente p left join notaClinica n on n.sesion = c
            where c.idPsicologo = :profesional and c.estado = 'COMPLETADA'
            order by c.fecha desc, c.hora desc, c.idCita desc
            """)
    List<SesionRealizada> listar(@Param("profesional") Integer idPsicologo);

    Optional<notaClinica> findBySesion_IdCitaAndSesion_IdPsicologo(Integer idCita, Integer idPsicologo);
}
