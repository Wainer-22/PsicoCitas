package com.psicocitas.repository;

import com.psicocitas.domain.estadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface estadoCitaRepository extends JpaRepository<estadoCita, Integer> {

    Optional<estadoCita> findByNombre(String nombre);
}