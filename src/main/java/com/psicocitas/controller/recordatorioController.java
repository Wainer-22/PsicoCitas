package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.service.recordatorioService;
import com.psicocitas.service.reservaService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/paciente/recordatorios")
public class recordatorioController {

    private final Mensajes textos;

    private final reservaService reservas;
    private final recordatorioService servicio;
    private static final String VOLVER = "redirect:/paciente/recordatorios";

    @GetMapping
    public String listado(@SessionAttribute Integer idUsuario, HttpSession sesion, Model model) {
        var actual = reservas.obtenerPaciente(idUsuario);
        synchronized (sesion) {
            if (sesion.getAttribute("tokenAvisos") == null) {
                sesion.setAttribute("tokenAvisos", UUID.randomUUID().toString());
            }
            model.addAttribute("tokenAvisos", sesion.getAttribute("tokenAvisos"));
        }
        model.addAttribute("ahora", LocalDateTime.now(recordatorioService.ZONA));
        model.addAttribute("canal", actual.getCanalRecordatorio());
        model.addAttribute("avisos", servicio.getBitacora(actual.getIdPaciente()));
        return "paciente/recordatorios";
    }

    @PostMapping("/guardar")
    public String guardar(@SessionAttribute Integer idUsuario, @RequestParam String canal,
            @RequestParam(required = false) String tokenAvisos, HttpSession sesion, RedirectAttributes atributos) {
        validar(sesion, tokenAvisos);
        var actual = reservas.obtenerPaciente(idUsuario);
        try {
            servicio.guardarCanal(actual.getIdPaciente(), canal);
            atributos.addFlashAttribute("mensaje", textos.get("mensaje.seGuardoTuCanalDeRecordatorios"));
        } catch (IllegalArgumentException e) {
            atributos.addFlashAttribute("error", e.getMessage());
        }
        return VOLVER;
    }

    @PostMapping("/enviar")
    public String enviar(@SessionAttribute Integer idUsuario, @RequestParam Integer idRecordatorio,
            @RequestParam String accion, @RequestParam(required = false) String tokenAvisos,
            HttpSession sesion, RedirectAttributes atributos) {
        validar(sesion, tokenAvisos);
        var actual = reservas.obtenerPaciente(idUsuario);
        try {
            boolean fallo = "fallo".equals(accion);
            if (!fallo && !"enviar".equals(accion) && !"reintentar".equals(accion)) {
                throw new IllegalArgumentException(textos.get("mensaje.accionNoValida"));
            }
            servicio.enviar(actual.getIdPaciente(), idRecordatorio, "reintentar".equals(accion), fallo);
            if (fallo) {
                atributos.addFlashAttribute("error", textos.get("mensaje.falloSimuladoPuedesReintentarElEnvio"));
            } else {
                atributos.addFlashAttribute("mensaje", textos.get("mensaje.envioSimuladoCorrectamentePuedesRevisarEl"));
            }
        } catch (IllegalArgumentException e) {
            atributos.addFlashAttribute("error", e.getMessage());
        }
        return VOLVER;
    }

    private void validar(HttpSession sesion, String token) {
        synchronized (sesion) {
            if (token == null || !token.equals(sesion.getAttribute("tokenAvisos"))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            sesion.removeAttribute("tokenAvisos");
        }
    }
}
