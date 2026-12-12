
package com.psicocitas.repository;

import com.psicocitas.domain.transaccionCita;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface transaccionCitaRepository
        extends JpaRepository<transaccionCita, Integer> {

    List<transaccionCita>
            findByIdCitaOrderByFechaOperacionDesc(
                    Integer idCita);

    List<transaccionCita>
            findByIdUsuarioOrderByFechaOperacionDesc(
                    Integer idUsuario);

    List<transaccionCita>
            findByTipoOperacionOrderByFechaOperacionDesc(
                    String tipoOperacion);

    List<transaccionCita>
            findAllByOrderByFechaOperacionDesc();
}
