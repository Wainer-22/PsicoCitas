package com.psicocitas.controller;

import com.psicocitas.service.bloqueoFechaService;
import com.psicocitas.service.bloqueoFechaService.Conflicto;
import com.psicocitas.service.bloqueoFechaService.Formulario;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/psicologo/bloqueos")
public class bloqueoFechaController {

    private final bloqueoFechaService servicio;
    private static final String VOLVER = "redirect:/psicologo/bloqueos";
    private static final String REVISION = "revisionBloqueos";

    private record Revision(String clave, Formulario formulario, List<Conflicto> conflictos) {}

    @ModelAttribute("tokenBloqueo")
    public String token(HttpSession sesion, jakarta.servlet.http.HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-store");
        synchronized (sesion) {
            if (sesion.getAttribute("tokenBloqueo") == null) {
                sesion.setAttribute("tokenBloqueo", UUID.randomUUID().toString());
            }
            return (String) sesion.getAttribute("tokenBloqueo");
        }
    }

    private void verificar(HttpSession sesion, String token) {
        if (token == null || !token.equals(sesion.getAttribute("tokenBloqueo"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @GetMapping
    public String listado(@SessionAttribute Integer idUsuario, Model model) {
        return mostrar(idUsuario, new Formulario(null, null, null, null, "", ""), model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@SessionAttribute Integer idUsuario, @PathVariable Integer id, Model model) {
        return mostrar(idUsuario, servicio.editar(idUsuario, id), model);
    }

    private String mostrar(Integer usuario, Formulario formulario, Model model) {
        model.addAttribute("formulario", formulario);
        model.addAttribute("hoy", LocalDate.now(bloqueoFechaService.ZONA));
        model.addAttribute("motivos", bloqueoFechaService.MOTIVOS);
        model.addAttribute("bloqueos", servicio.listar(usuario));
        return "psicologo/bloqueos";
    }

    private String revisar(Integer usuario, Formulario f, List<Conflicto> conflictos, HttpSession sesion,
            Model model) {
        if (!conflictos.isEmpty()) {
            var revision = new Revision(UUID.randomUUID().toString(), f, conflictos);
            sesion.setAttribute(REVISION, revision);
            model.addAttribute("revision", revision.clave());
            model.addAttribute("conflictos", conflictos);
        }
        return mostrar(usuario, f, model);
    }

    @PostMapping("/guardar")
    public String guardar(@SessionAttribute Integer idUsuario, HttpSession sesion, Model model,
            @RequestParam(required = false) String token, @RequestParam(required = false) Integer idBloqueo,
            @RequestParam(required = false) Long version, @RequestParam(defaultValue = "") String motivo,
            @RequestParam(defaultValue = "") String detalle,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
            RedirectAttributes mensajes) {
        verificar(sesion, token);
        sesion.removeAttribute(REVISION);
        var f = new Formulario(idBloqueo, version, inicio, fin, motivo, detalle);
        try {
            var conflictos = servicio.guardar(idUsuario, f);
            if (!conflictos.isEmpty()) {
                return revisar(idUsuario, f, conflictos, sesion, model);
            }
            mensajes.addFlashAttribute("mensaje", "Bloqueo guardado. La disponibilidad ya está actualizada.");
            return VOLVER;
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return mostrar(idUsuario, f, model);
        }
    }

    @PostMapping("/eliminar")
    public String eliminar(@SessionAttribute Integer idUsuario, HttpSession sesion,
            @RequestParam(required = false) String token, @RequestParam Integer idBloqueo,
            @RequestParam Long version, RedirectAttributes mensajes) {
        verificar(sesion, token);
        sesion.removeAttribute(REVISION);
        try {
            servicio.eliminar(idUsuario, idBloqueo, version);
            mensajes.addFlashAttribute("mensaje", "Se liberaron las fechas según tu horario habitual.");
        } catch (IllegalArgumentException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return VOLVER;
    }

    @PostMapping("/cancelar-cita")
    public String cancelar(@SessionAttribute Integer idUsuario, HttpSession sesion, Model model,
            @RequestParam(required = false) String token, @RequestParam String revision,
            @RequestParam Integer idCita, @RequestParam(defaultValue = "false") boolean confirmar) {
        verificar(sesion, token);
        Revision pendiente;
        synchronized (sesion) {
            if (!confirmar || !(sesion.getAttribute(REVISION) instanceof Revision r)
                    || !r.clave().equals(revision)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Revisa los conflictos nuevamente.");
            }
            pendiente = r;
            sesion.removeAttribute(REVISION);
        }
        var cita = pendiente.conflictos().stream().filter(c -> c.cancelable() && c.id().equals(idCita))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        try {
            var restantes = servicio.cancelar(idUsuario, pendiente.formulario(), idCita, cita.horario());
            model.addAttribute("mensaje", restantes.isEmpty()
                    ? "Cita cancelada. Ya puedes guardar el bloqueo." : "Cita cancelada. Quedan citas por revisar.");
            return revisar(idUsuario, pendiente.formulario(), restantes, sesion, model);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return mostrar(idUsuario, pendiente.formulario(), model);
        }
    }
}
