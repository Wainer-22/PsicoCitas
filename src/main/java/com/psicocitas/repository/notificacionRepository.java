package com.psicocitas.repository;

import com.psicocitas.domain.notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface notificacionRepository extends JpaRepository<notificacion, Integer> {

    List<notificacion> findByUsuario_IdUsuarioOrderByFechaCreacionDesc(Integer idUsuario);

    long countByUsuario_IdUsuarioAndLeidaFalse(Integer idUsuario);
}