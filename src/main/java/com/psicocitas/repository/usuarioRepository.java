package com.psicocitas.repository;

import com.psicocitas.domain.usuario;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface usuarioRepository extends JpaRepository<usuario, Integer> {

    Optional<usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdUsuarioNot(String correo, Integer idUsuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<usuario> findConBloqueoByIdUsuario(Integer idUsuario);
}
