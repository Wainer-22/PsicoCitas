
package com.psicocitas.repository;

import com.psicocitas.domain.psicologo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface psicologoRepository
        extends JpaRepository<psicologo, Integer> {

    long countByActivoTrueAndUsuario_ActivoTrueAndUsuario_Rol(String rol);

    List<psicologo> findByActivoTrue();

    record ProfesionalReporte(Integer id, String nombre, boolean activo) {}

    @Query("""
            select p.idPsicologo, concat(u.nombre, ' ', u.apellidos),
                   case when p.activo = true and u.activo = true and u.rol = 'PSICOLOGO' then true else false end
            from psicologo p join p.usuario u
            where (p.activo = true and u.activo = true and u.rol = 'PSICOLOGO')
               or exists (select c.idCita from cita c where c.idPsicologo = p.idPsicologo)
            order by u.nombre, u.apellidos, p.idPsicologo
            """)
    List<ProfesionalReporte> paraReporte();

    Optional<psicologo> findByUsuario_IdUsuario(
            Integer idUsuario);

    @EntityGraph(attributePaths = {"usuario", "especialidad", "adicionales"})
    List<psicologo> findAllByOrderByUsuario_NombreAscUsuario_ApellidosAscIdPsicologoAsc();

    @EntityGraph(attributePaths = {"usuario", "especialidad", "adicionales"})
    @Query("""
            select distinct p from psicologo p
            where p.activo = true and p.usuario.activo = true and p.usuario.rol = 'PSICOLOGO'
              and (:id is null or (p.especialidad.idEspecialidad = :id and p.especialidad.activo = true)
                   or exists (select a from p.adicionales a where a.idEspecialidad = :id and a.activo = true))
            order by p.idPsicologo
            """)
    List<psicologo> directorio(@Param("id") Integer id);

    @EntityGraph(attributePaths = {"usuario", "especialidad", "adicionales"})
    Optional<psicologo> findConEspecialidadesByIdPsicologo(Integer idPsicologo);

    boolean existsByEspecialidad_IdEspecialidadOrAdicionales_IdEspecialidad(Integer principal, Integer adicional);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM psicologo p "
            + "WHERE p.idPsicologo = :id")
    Optional<psicologo> buscarConBloqueo(
            @Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<psicologo> findConBloqueoByUsuario_IdUsuario(Integer idUsuario);

    Optional<psicologo> findByNumeroColegiadoIgnoreCase(String numeroColegiado);
}
