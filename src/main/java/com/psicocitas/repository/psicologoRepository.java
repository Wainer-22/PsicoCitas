
package com.psicocitas.repository;

import com.psicocitas.domain.psicologo;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface psicologoRepository
        extends JpaRepository<psicologo, Integer> {

    long countByActivoTrueAndUsuario_ActivoTrueAndUsuario_Rol(String rol);

    List<psicologo> findByActivoTrue();

    Optional<psicologo> findByUsuario_IdUsuario(
            Integer idUsuario);

    record Asociacion(Integer idEspecialidad, String nombre, boolean activo) {}

    @Query("""
            select p.especialidad.idEspecialidad, concat(u.nombre, ' ', u.apellidos),
                   case when p.activo = true and u.activo = true and u.rol = 'PSICOLOGO' then true else false end
            from psicologo p join p.usuario u order by u.nombre, u.apellidos
            """)
    List<Asociacion> listarAsociaciones();

    boolean existsByEspecialidad_IdEspecialidad(Integer idEspecialidad);

    List<psicologo> findByEspecialidad_IdEspecialidad(
            Integer idEspecialidad);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM psicologo p "
            + "WHERE p.idPsicologo = :id")
    Optional<psicologo> buscarConBloqueo(
            @Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<psicologo> findConBloqueoByUsuario_IdUsuario(Integer idUsuario);

    Optional<psicologo> findByNumeroColegiadoIgnoreCase(String numeroColegiado);
}
