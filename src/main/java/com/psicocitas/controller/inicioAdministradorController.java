package com.psicocitas.controller;

import com.psicocitas.service.administradorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.SessionAttribute;

@Controller
@RequiredArgsConstructor
public class inicioAdministradorController {

    private final administradorService administracion;

    @GetMapping("/administrador/inicio")
    public String inicio(@SessionAttribute Integer idUsuario, Model model) {
        model.addAttribute("panel", administracion.getPanel(idUsuario));
        return "administrador/inicio";
    }
}
