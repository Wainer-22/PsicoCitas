package com.psicocitas.service;

import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.psicologoRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class psicologoService {

    private final psicologoRepository psicologoRepository;

    private boolean disponible(psicologo profesional) {
        var cuenta = profesional.getUsuario();
        return profesional.isActivo() && cuenta != null && cuenta.isActivo()
                && "PSICOLOGO".equals(cuenta.getRol());
    }

    @Transactional(readOnly = true)
    public List<psicologo> getPsicologosActivos() {
        return psicologoRepository.findByActivoTrue().stream()
                .filter(this::disponible)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<psicologo> getPsicologoActivo(Integer idPsicologo) {
        return psicologoRepository.findById(idPsicologo).filter(this::disponible);
    }
}
