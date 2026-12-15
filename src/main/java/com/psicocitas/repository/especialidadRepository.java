package com.psicocitas.repository;

import com.psicocitas.domain.especialidad;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface especialidadRepository extends JpaRepository<especialidad, Integer> {

    long countByActivoTrue();

    List<especialidad> findByActivoTrue();

    List<especialidad> findByActivoTrueOrderByNombreAsc();
}
