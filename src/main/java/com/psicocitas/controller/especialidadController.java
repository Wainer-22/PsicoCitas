package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.form.EspecialidadForm;
import com.psicocitas.service.especialidadService;
import com.psicocitas.service.especialidadService.Datos;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;
import java.util.Set;
import com.psicocitas.service.especialidadService.Asignacion;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/administrador/especialidades")
public class especialidadController {

    private final Mensajes textos;

    private final especialidadService servicio;
    private static final String VOLVER = "redirect:/administrador/especialidades";
    private record Permiso(String token, Datos anterior) {}

    private String emitir(HttpSession sesion, String clave, Datos anterior) {
        synchronized (sesion) {
            if (sesion.getAttribute(clave) instanceof Permiso previo
                    && Objects.equals(previo.anterior(), anterior)) {
                return previo.token();
            }
            var permiso = new Permiso(UUID.randomUUID().toString(), anterior);
            sesion.setAttribute(clave, permiso);
            return permiso.token();
        }
    }

    private Datos consumir(HttpSession sesion, String clave, String token) {
        synchronized (sesion) {
            if (!(sesion.getAttribute(clave) instanceof Permiso permiso) || !permiso.token().equals(token)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            sesion.removeAttribute(clave);
            return permiso.anterior();
        }
    }

    private String mostrar(EspecialidadForm datos, Datos anterior, Model model, HttpSession sesion) {
        var filas = servicio.listar();
        var tokens = new HashMap<Integer, String>();
        for (var fila : filas) {
            if (fila.asociados().isEmpty()) {
                var id = fila.datos().id();
                tokens.put(id, emitir(sesion, "eliminarEspecialidad:" + id, fila.datos()));
            }
        }
        model.addAttribute("especialidad", datos);
        model.addAttribute("especialidades", filas);
        model.addAttribute("tokensEliminar", tokens);
        model.addAttribute("tokenGuardar", emitir(sesion, "guardarEspecialidad:" + datos.getIdEspecialidad(), anterior));
        return "administrador/especialidades";
    }

    @GetMapping
    public String listado(Model model, HttpSession sesion) {
        return mostrar(new EspecialidadForm(), null, model, sesion);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, HttpSession sesion) {
        var anterior = servicio.consultar(id);
        var datos = new EspecialidadForm();
        datos.setIdEspecialidad(id);
        datos.setNombre(anterior.nombre());
        datos.setDescripcion(anterior.descripcion());
        return mostrar(datos, anterior, model, sesion);
    }

    private record Revision(String token, Asignacion asignacion) {}

    @GetMapping("/{id}/asignar")
    public String asignar(@PathVariable Integer id, Model model, HttpSession sesion) {
        var asignacion = servicio.prepararAsignacion(id);
        var revision = new Revision(UUID.randomUUID().toString(), asignacion);
        sesion.setAttribute("asignacion:" + id, revision);
        model.addAttribute("asignacion", asignacion);
        model.addAttribute("tokenAsignar", revision.token());
        return mostrar(new EspecialidadForm(), null, model, sesion);
    }

    @PostMapping("/{id}/asignar")
    public String guardarAsignacion(@PathVariable Integer id, @SessionAttribute Integer idUsuario,
            @RequestParam(defaultValue = "") String token, @RequestParam(required = false) Set<Integer> psicologos,
            HttpSession sesion, RedirectAttributes avisos) {
        String clave = "asignacion:" + id;
        Asignacion anterior;
        synchronized (sesion) {
            if (!(sesion.getAttribute(clave) instanceof Revision revision) || !revision.token().equals(token)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            sesion.removeAttribute(clave);
            anterior = revision.asignacion();
        }
        try {
            servicio.asignar(idUsuario, anterior, psicologos == null ? Set.of() : psicologos);
            avisos.addFlashAttribute("mensaje", textos.get("especialidad.asignada", anterior.especialidad().nombre()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            avisos.addFlashAttribute("error", e.getMessage());
        }
        return VOLVER;
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("especialidad") EspecialidadForm datos, BindingResult errores,
            @RequestParam(defaultValue = "") String token, @SessionAttribute Integer idUsuario,
            HttpSession sesion, Model model, RedirectAttributes avisos) {
        var anterior = consumir(sesion, "guardarEspecialidad:" + datos.getIdEspecialidad(), token);
        if (!errores.hasErrors()) {
            try {
                servicio.guardar(idUsuario, datos, anterior);
                avisos.addFlashAttribute("mensaje", anterior == null ? textos.get("mensaje.especialidadRegistrada") : textos.get("mensaje.especialidadActualizada"));
                return VOLVER;
            } catch (IllegalArgumentException e) {
                errores.rejectValue("nombre", "duplicado", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errores.rejectValue("nombre", "duplicado", textos.get("mensaje.yaExisteUnaEspecialidadConEse"));
            } catch (IllegalStateException e) {
                avisos.addFlashAttribute("error", e.getMessage());
                return VOLVER;
            }
        }
        return mostrar(datos, anterior, model, sesion);
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Integer idEspecialidad, @RequestParam(defaultValue = "") String token,
            @SessionAttribute Integer idUsuario, HttpSession sesion, RedirectAttributes avisos) {
        var anterior = consumir(sesion, "eliminarEspecialidad:" + idEspecialidad, token);
        try {
            servicio.eliminar(idUsuario, anterior);
            avisos.addFlashAttribute("mensaje", textos.get("mensaje.especialidadEliminada"));
        } catch (IllegalStateException e) {
            avisos.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            avisos.addFlashAttribute("error", textos.get("mensaje.laEspecialidadSigueVinculadaAUn"));
        }
        return VOLVER;
    }
}
