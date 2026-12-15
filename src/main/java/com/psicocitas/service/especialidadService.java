package com.psicocitas.service;

import com.psicocitas.domain.especialidad;
import com.psicocitas.form.EspecialidadForm;
import com.psicocitas.repository.especialidadRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.domain.psicologo;
import com.psicocitas.repository.usuarioRepository;
import java.text.Collator;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashMap;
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

    public record Asociacion(Integer id, String nombre, boolean activo, boolean principal, boolean adicional) {}
    public record Asignacion(Datos especialidad, List<Asociacion> opciones) {}

    private Asociacion asociacion(psicologo p, Integer id) {
        var cuenta = p.getUsuario();
        return new Asociacion(p.getIdPsicologo(), cuenta.getNombre() + " " + cuenta.getApellidos(),
                p.isActivo() && cuenta.isActivo() && "PSICOLOGO".equals(cuenta.getRol()),
                p.getEspecialidad().getIdEspecialidad().equals(id),
                p.getAdicionales().stream().anyMatch(e -> e.getIdEspecialidad().equals(id)));
    }

    public record Fila(Datos datos, List<Asociacion> asociados) {}

    @Transactional(readOnly = true)
    public List<Fila> listar() {
        var asociados = new HashMap<Integer, List<Asociacion>>();
        for (var p : profesionales.findAllByOrderByUsuario_NombreAscUsuario_ApellidosAscIdPsicologoAsc()) {
            var id = p.getEspecialidad().getIdEspecialidad();
            asociados.computeIfAbsent(id, k -> new ArrayList<>()).add(asociacion(p, id));
            for (var extra : p.getAdicionales()) {
                var otro = extra.getIdEspecialidad();
                asociados.computeIfAbsent(otro, k -> new ArrayList<>()).add(asociacion(p, otro));
            }
        }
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

    private Asignacion opciones(Datos datos, List<psicologo> perfiles) {
        return new Asignacion(datos, perfiles.stream().map(p -> asociacion(p, datos.id())).toList());
    }

    @Transactional(readOnly = true)
    public Asignacion prepararAsignacion(Integer id) {
        return opciones(consultar(id), profesionales.findAllByOrderByUsuario_NombreAscUsuario_ApellidosAscIdPsicologoAsc());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void asignar(Integer actor, Asignacion anterior, Set<Integer> seleccion) {
        bloquear(actor);
        var especialidad = vigente(anterior.especialidad());
        var perfiles = profesionales.findAllByOrderByUsuario_NombreAscUsuario_ApellidosAscIdPsicologoAsc();
        if (!especialidad.isActivo() || !anterior.equals(opciones(anterior.especialidad(), perfiles))) {
            throw new IllegalStateException("Las asignaciones cambiaron. Revisa los perfiles antes de guardar.");
        }
        // Las principales solo se sustituyen desde Usuarios. No modificar perfiles históricos.
        var editables = new HashMap<Integer, psicologo>();
        for (var p : perfiles) {
            var opcion = asociacion(p, anterior.especialidad().id());
            if (opcion.activo() && !opcion.principal()) {
                editables.put(opcion.id(), p);
            }
        }
        if (!editables.keySet().containsAll(seleccion)) {
            throw new IllegalArgumentException("Selecciona perfiles activos que no tengan esta especialidad como principal.");
        }
        editables.forEach((id, perfil) -> {
            if (seleccion.contains(id)) {
                perfil.getAdicionales().add(especialidad);
            } else {
                perfil.getAdicionales().remove(especialidad);
            }
        });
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
        if (profesionales.existsByEspecialidad_IdEspecialidadOrAdicionales_IdEspecialidad(anterior.id(), anterior.id())) {
            throw new IllegalStateException("No se puede eliminar una especialidad con psicólogos asociados.");
        }
        especialidades.delete(registro);
        especialidades.flush();
    }
}
