package com.psicocitas.repository;

import com.psicocitas.domain.psicologo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface psicologoRepository extends JpaRepository<psicologo, Integer> {

    List<psicologo> findByActivoTrue();

    Optional<psicologo> findByUsuario_IdUsuario(Integer idUsuario);

    List<psicologo> findByEspecialidad_IdEspecialidad(Integer idEspecialidad);
}