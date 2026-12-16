package com.psicocitas.service;

import com.psicocitas.domain.cita;
import com.psicocitas.domain.notaClinica;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.notaClinicaRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class notaClinicaService {

    private final Mensajes textos;

    private final atencionService atenciones;
    private final citaRepository citas;
    private final notaClinicaRepository notas;

    public record Detalle(cita sesion, notaClinica nota) {
        public long version() {
            return nota == null ? -1L : nota.getVersion();
        }
    }

    public List<notaClinicaRepository.SesionRealizada> listar(Integer idUsuario) {
        return notas.listar(atenciones.profesional(idUsuario).getIdPsicologo());
    }

    public Detalle consultar(Integer idUsuario, Integer idCita) {
        var profesional = atenciones.profesional(idUsuario).getIdPsicologo();
        var sesion = citas.findByIdCitaAndIdPsicologoAndEstado(idCita, profesional, "COMPLETADA")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new Detalle(sesion, notas.findBySesion_IdCitaAndSesion_IdPsicologo(idCita, profesional)
                .orElse(null));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardar(Integer idUsuario, Integer idCita, LocalDateTime horario, long version, String contenido) {
        var profesional = atenciones.profesional(idUsuario).getIdPsicologo();
        // Serializar también la primera escritura, cuando aún no existe una nota que bloquear.
        var sesion = citas.findByIdCitaAndIdPsicologo(idCita, profesional)
                .filter(c -> "COMPLETADA".equals(c.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var nota = notas.findBySesion_IdCitaAndSesion_IdPsicologo(idCita, profesional).orElse(null);
        if (!sesion.getFecha().atTime(sesion.getHora()).equals(horario)
                || version != (nota == null ? -1L : nota.getVersion())) {
            throw new OptimisticLockingFailureException(textos.get("mensaje.laSesionOLaNotaCambio"));
        }
        String texto = contenido == null ? "" : contenido.replace("\r\n", "\n").replace('\r', '\n');
        if (texto.isBlank() || texto.length() > 5000) {
            throw new IllegalArgumentException(textos.get("mensaje.escribeUnaNotaDeEntre1"));
        }

        var ahora = LocalDateTime.now(ZoneId.of("America/Costa_Rica"));
        if (nota == null) {
            nota = new notaClinica();
            nota.setSesion(sesion);
            nota.setFechaCreacion(ahora);
        }
        nota.setContenido(texto.strip());
        nota.setFechaActualizacion(ahora);
        notas.saveAndFlush(nota);
    }
}
