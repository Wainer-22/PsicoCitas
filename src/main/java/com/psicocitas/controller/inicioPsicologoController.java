package com.psicocitas.controller;

import com.psicocitas.service.atencionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

@Controller
@RequiredArgsConstructor
public class inicioPsicologoController {

    private final atencionService atenciones;

    @GetMapping("/psicologo/inicio")
    public String inicio(@SessionAttribute Integer idUsuario, Model model) {
        model.addAttribute("idioma", java.util.Locale.forLanguageTag("es-CR"));
        model.addAttribute("resumen", atenciones.getResumen(idUsuario));
        return "psicologo/inicio";
    }
}
