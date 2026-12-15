
package com.psicocitas.repository;

import com.psicocitas.domain.paciente;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface pacienteRepository
        extends JpaRepository<paciente, Integer> {

    long countByActivoTrueAndUsuario_ActivoTrueAndUsuario_Rol(String rol);

    List<paciente> findByActivoTrue();

    boolean existsByCorreo(String correo);

    boolean existsByCorreoIgnoreCaseAndIdPacienteNot(String correo, Integer idPaciente);

    Optional<paciente> findByUsuario_IdUsuario(
            Integer idUsuario);

    Optional<paciente> findByCorreoIgnoreCase(
            String correo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM paciente p WHERE p.idPaciente = :id")
    Optional<paciente> buscarConBloqueo(
            @Param("id") Integer idPaciente);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<paciente> findConBloqueoByUsuario_IdUsuario(Integer idUsuario);
}
