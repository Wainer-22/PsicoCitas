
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
