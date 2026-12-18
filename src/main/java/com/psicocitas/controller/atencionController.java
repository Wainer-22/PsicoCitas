package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.service.atencionService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/psicologo/estados")
public class atencionController {

    private final Mensajes textos;

    private final atencionService atenciones;

    @GetMapping
    public String listado(@SessionAttribute Integer idUsuario, HttpSession sesion, Model model) {
        var citas = atenciones.listar(idUsuario);
        var tokens = new HashMap<Integer, String>();
        for (var fila : citas) {
            if (fila.permiteCierre()) {
                tokens.put(fila.actual().getIdCita(), TokenCita.emitir(sesion, "cierre", fila.actual()));
            }
        }
        model.addAttribute("tokens", tokens);
        model.addAttribute("sesiones", citas);
        return "psicologo/estados";
    }

    @PostMapping
    public String cerrar(@SessionAttribute Integer idUsuario, HttpSession sesion,
            @RequestParam Integer idCita, @RequestParam String resultado,
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String vista,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            RedirectAttributes mensajes) {
        var horario = TokenCita.consumir(sesion, "cierre", idCita, token);
        try {
            atenciones.cerrar(idUsuario, idCita, horario, resultado);
            mensajes.addFlashAttribute("mensaje", "COMPLETADA".equals(resultado)
                    ? textos.get("mensaje.citaMarcadaComoRealizada") : textos.get("mensaje.inasistenciaRegistrada"));
        } catch (IllegalArgumentException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        if (fecha != null && vista != null && Set.of("dia", "semana", "mes").contains(vista)) {
            mensajes.addAttribute("vista", vista).addAttribute("fecha", fecha.toString());
            return "redirect:/psicologo/agenda";
        }
        return "redirect:/psicologo/estados";
    }
}
