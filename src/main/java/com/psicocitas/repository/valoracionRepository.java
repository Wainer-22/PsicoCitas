package com.psicocitas.repository;

import com.psicocitas.domain.valoracion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface valoracionRepository extends JpaRepository<valoracion, Integer> {

    Optional<valoracion> findByCita_IdCita(Integer idCita);
}