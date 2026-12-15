package com.psicocitas.service;

import com.psicocitas.domain.especialidad;
import com.psicocitas.form.EspecialidadForm;
import com.psicocitas.repository.especialidadRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.psicologoRepository.Asociacion;
import com.psicocitas.repository.usuarioRepository;
import java.text.Collator;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class especialidadService {

    private final especialidadRepository especialidades;
    private final psicologoRepository profesionales;
    private final usuarioRepository usuarios;

    public record Datos(Integer id, String nombre, String descripcion, boolean activo) {
        static Datos de(especialidad e) {
            return new Datos(e.getIdEspecialidad(), e.getNombre(), e.getDescripcion(), e.isActivo());
        }
    }

    public record Fila(Datos datos, List<Asociacion> asociados) {}

    @Transactional(readOnly = true)
    public List<Fila> listar() {
        var asociados = profesionales.listarAsociaciones().stream()
                .collect(Collectors.groupingBy(Asociacion::idEspecialidad));
        var orden = Collator.getInstance(Locale.forLanguageTag("es-CR"));
        return especialidades.findAll().stream()
                .sorted(Comparator.comparing(especialidad::getNombre, orden))
                .map(e -> new Fila(Datos.de(e), asociados.getOrDefault(e.getIdEspecialidad(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public Datos consultar(Integer id) {
        return especialidades.findById(id).map(Datos::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // Mismo orden de bloqueo que Usuarios al asignar una especialidad principal.
    private void bloquear(Integer actor) {
        if (!usuarios.bloquearAdministradores().contains(actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private especialidad vigente(Datos anterior) {
        return especialidades.findById(anterior.id())
                .filter(e -> Datos.de(e).equals(anterior))
                .orElseThrow(() -> new IllegalStateException("La especialidad cambió o ya no existe. Revisa el listado."));
    }

    private String clave(String nombre) {
        return Normalizer.normalize(EspecialidadForm.limpiarNombre(nombre), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void guardar(Integer actor, EspecialidadForm datos, Datos anterior) {
        bloquear(actor);
        var registro = anterior == null ? new especialidad() : vigente(anterior);
        var nombre = clave(datos.getNombre());
        if (especialidades.findAll().stream().anyMatch(e ->
                !e.getIdEspecialidad().equals(registro.getIdEspecialidad()) && clave(e.getNombre()).equals(nombre))) {
            throw new IllegalArgumentException("Ya existe una especialidad con ese nombre.");
        }
        registro.setNombre(datos.getNombre());
        registro.setDescripcion(datos.getDescripcion());
        especialidades.saveAndFlush(registro);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Integer actor, Datos anterior) {
        bloquear(actor);
        var registro = vigente(anterior);
        if (profesionales.existsByEspecialidad_IdEspecialidad(anterior.id())) {
            throw new IllegalStateException("No se puede eliminar una especialidad con psicólogos asociados.");
        }
        especialidades.delete(registro);
        especialidades.flush();
    }
}
