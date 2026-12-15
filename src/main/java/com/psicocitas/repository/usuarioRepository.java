package com.psicocitas.repository;

import com.psicocitas.domain.usuario;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface usuarioRepository extends JpaRepository<usuario, Integer> {

    long countByActivoTrue();

    Optional<usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdUsuarioNot(String correo, Integer idUsuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<usuario> findConBloqueoByIdUsuario(Integer idUsuario);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u.idUsuario from usuario u where u.rol = 'ADMINISTRADOR' and u.activo = true order by u.idUsuario")
    List<Integer> bloquearAdministradores();

    record Cuenta(Integer id, String nombre, String correo, String rol, boolean activo, long citas) {}

    @Query("""
            select u.idUsuario, concat(u.nombre, ' ', u.apellidos), u.correo, u.rol, u.activo,
                   (select count(c) from cita c
                    where c.paciente.usuario.idUsuario = u.idUsuario or c.psicologo.usuario.idUsuario = u.idUsuario)
            from usuario u order by u.apellidos, u.nombre, u.idUsuario
            """)
    List<Cuenta> listarCuentas();
}
