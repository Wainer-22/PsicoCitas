package com.psicocitas.controller;

import com.psicocitas.service.notaClinicaService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/psicologo/notas")
public class notaClinicaController {

    private final notaClinicaService notas;

    @ModelAttribute
    public void privacidad(HttpServletResponse respuesta) {
        respuesta.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    @GetMapping
    public String listado(@SessionAttribute Integer idUsuario, Model model) {
        model.addAttribute("sesiones", notas.listar(idUsuario));
        return "psicologo/notas";
    }

    @GetMapping("/{idCita}")
    public String consultar(@SessionAttribute Integer idUsuario, @PathVariable Integer idCita,
            HttpSession sesion, Model model) {
        var detalle = notas.consultar(idUsuario, idCita);
        return mostrar(detalle, detalle.nota() == null, sesion, model);
    }

    @GetMapping("/{idCita}/editar")
    public String editar(@SessionAttribute Integer idUsuario, @PathVariable Integer idCita,
            HttpSession sesion, Model model) {
        var detalle = notas.consultar(idUsuario, idCita);
        if (detalle.nota() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return mostrar(detalle, true, sesion, model);
    }

    private String mostrar(notaClinicaService.Detalle detalle, boolean editar, HttpSession sesion, Model model) {
        model.addAttribute("c", detalle.sesion());
        model.addAttribute("nota", detalle.nota());
        model.addAttribute("editar", editar);
        if (editar) {
            model.addAttribute("version", detalle.version());
            model.addAttribute("token", TokenCita.emitir(sesion, "nota-" + detalle.version(), detalle.sesion()));
            if (!model.containsAttribute("contenido")) {
                model.addAttribute("contenido", detalle.nota() == null ? "" : detalle.nota().getContenido());
            }
        }
        return "psicologo/nota";
    }

    @PostMapping("/guardar")
    public String guardar(@SessionAttribute Integer idUsuario, @RequestParam Integer idCita,
            @RequestParam long version, @RequestParam(required = false) String token,
            @RequestParam(defaultValue = "") String contenido, HttpSession sesion, Model model,
            RedirectAttributes mensajes, HttpServletResponse respuesta) {
        LocalDateTime horario;
        try {
            horario = TokenCita.consumir(sesion, "nota-" + version, idCita, token);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode() != HttpStatus.FORBIDDEN) {
                throw e;
            }
            model.addAttribute("error", "El formulario ya se utilizó o dejó de ser válido. "
                    + "No se guardaron los cambios. Vuelve a abrir la sesión desde Notas clínicas.");
            respuesta.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return "psicologo/notas";
        }
        try {
            notas.guardar(idUsuario, idCita, horario, version, contenido);
            mensajes.addFlashAttribute("mensaje", "Nota guardada correctamente.");
        } catch (IllegalArgumentException e) {
            var detalle = notas.consultar(idUsuario, idCita);
            if (detalle.version() == version) {
                model.addAttribute("error", e.getMessage());
                model.addAttribute("contenido", contenido);
                return mostrar(detalle, true, sesion, model);
            }
            mensajes.addFlashAttribute("error", "La nota cambió. Revisa la versión guardada.");
        } catch (OptimisticLockingFailureException e) {
            mensajes.addFlashAttribute("error", "La nota cambió. Revisa la versión guardada antes de editar.");
        }
        return "redirect:/psicologo/notas/" + idCita;
    }
}
