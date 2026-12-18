package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.service.reporteService;
import com.psicocitas.service.reporteService.Filtros;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
@RequiredArgsConstructor
public class reporteController {

    private final Mensajes textos;

    private final reporteService reportes;

    @GetMapping("/administrador/reportes")
    public String listado(@ModelAttribute("filtros") Filtros filtros, BindingResult errores, Model model) {
        var profesionales = reportes.getProfesionales();
        model.addAttribute("profesionales", profesionales);
        model.addAttribute("estados", reporteService.ESTADOS);
        if (errores.hasErrors()) {
            model.addAttribute("error", textos.get("mensaje.revisaLasFechasYSeleccionaUn"));
        } else {
            try {
                model.addAttribute("reporte", reportes.generar(filtros, profesionales));
            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        return "administrador/reportes";
    }
}
