package com.psicocitas.controller;

import com.psicocitas.service.agendaService;
import com.psicocitas.service.agendaService.Estado;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

@Controller
@RequiredArgsConstructor
public class agendaController {

    private final agendaService agendas;

    @GetMapping("/psicologo/agenda")
    public String agenda(@SessionAttribute Integer idUsuario,
            @RequestParam(defaultValue = "dia") String vista,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            HttpSession sesion, HttpServletResponse respuesta, Model model) {
        respuesta.setHeader("Cache-Control", "no-store");
        var agenda = agendas.consultar(idUsuario, vista, fecha);
        var tokens = new HashMap<Integer, String>();
        for (var dia : agenda.dias()) {
            for (var turno : dia.visibles()) {
                if (turno.estado() == Estado.PENDIENTE) {
                    var c = turno.actual();
                    tokens.put(c.getIdCita(), TokenCita.emitir(sesion, "cierre", c));
                }
            }
        }
        model.addAttribute("agenda", agenda);
        model.addAttribute("tokens", tokens);
        model.addAttribute("estados", Estado.values());
        model.addAttribute("idioma", Locale.forLanguageTag("es-CR"));
        return "psicologo/agenda";
    }
}
