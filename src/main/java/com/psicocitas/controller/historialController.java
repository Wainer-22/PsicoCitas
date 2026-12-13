package com.psicocitas.controller;

import com.psicocitas.domain.cita;
import com.psicocitas.repository.citaRepository;
import com.psicocitas.service.pacienteService;
import com.psicocitas.service.reservaService;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/paciente/citas")
public class historialController {

    private final citaRepository citaRepository;
    private final reservaService reservaService;
    private final pacienteService pacienteService;
    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");

    @GetMapping
    public String misCitas(@SessionAttribute Integer idUsuario, Model model) {
        var paciente = reservaService.obtenerPaciente(idUsuario);
        var todas = citaRepository.findByIdPacienteOrderByFechaDescHoraDesc(paciente.getIdPaciente());
        var proximas = new ArrayList<cita>();
        var ahora = LocalDateTime.now(ZONA);
        for (var cita : todas) {
            if (pacienteService.esProxima(cita, ahora)) {
                proximas.add(cita);
            }
        }
        Collections.reverse(proximas);
        model.addAttribute("proximas", proximas);
        return "paciente/misCitas";
    }

    @GetMapping("/historial")
    public String historial(@SessionAttribute Integer idUsuario,
            @RequestParam(defaultValue = "") String inicio,
            @RequestParam(defaultValue = "") String fin, Model model) {
        model.addAttribute("inicio", inicio);
        model.addAttribute("fin", fin);
        try {
            var desde = inicio.isBlank() ? null : LocalDate.parse(inicio);
            var hasta = fin.isBlank() ? null : LocalDate.parse(fin);
            model.addAttribute("historial", pacienteService.getHistorial(idUsuario, desde, hasta));
        } catch (DateTimeParseException e) {
            model.addAttribute("error", "Introduce fechas válidas para consultar el historial.");
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "paciente/historial";
    }

    @GetMapping("/detalle")
    public String detalle(@SessionAttribute Integer idUsuario, @RequestParam Integer idCita,
            @RequestParam(defaultValue = "") String inicio,
            @RequestParam(defaultValue = "") String fin,
            @RequestParam(defaultValue = "false") boolean desdeHistorial, Model model) {
        model.addAttribute("desdeHistorial", desdeHistorial);
        model.addAttribute("inicio", inicio);
        model.addAttribute("fin", fin);
        var paciente = reservaService.obtenerPaciente(idUsuario);
        var actual = reservaService.getCitaPaciente(idCita, paciente.getIdPaciente());
        model.addAttribute("cita", actual);
        model.addAttribute("editable", pacienteService.esProxima(actual, LocalDateTime.now(ZONA)));
        return "paciente/detalleCita";
    }

    @GetMapping("/cancelar")
    public String cancelar(@SessionAttribute Integer idUsuario, @RequestParam Integer idCita,
            HttpSession sesion, Model model, RedirectAttributes atributos) {
        var paciente = reservaService.obtenerPaciente(idUsuario);
        var actual = reservaService.getCitaPaciente(idCita, paciente.getIdPaciente());
        if (!pacienteService.esProxima(actual, LocalDateTime.now(ZONA))) {
            atributos.addFlashAttribute("error", "Esta cita ya no se puede cancelar.");
            return "redirect:/paciente/citas";
        }
        model.addAttribute("cita", actual);
        model.addAttribute("motivos", reservaService.MOTIVOS);
        model.addAttribute("tokenCancelar", TokenCita.emitir(sesion, "cancelar", actual));
        return "paciente/cancelar";
    }

    @PostMapping("/cancelar")
    public String cancelarCita(@SessionAttribute Integer idUsuario, @RequestParam Integer idCita,
            @RequestParam(required = false) String tokenCancelar,
            @RequestParam(defaultValue = "") String motivo,
            @RequestParam(required = false) String comentario,
            HttpSession sesion, RedirectAttributes atributos) {
        var original = TokenCita.consumir(sesion, "cancelar", idCita, tokenCancelar);
        try {
            reservaService.cancelar(idUsuario, idCita, original, motivo, comentario);
            atributos.addFlashAttribute("mensaje", "Tu cita se canceló correctamente.");
        } catch (IllegalArgumentException e) {
            atributos.addFlashAttribute("error", e.getMessage());
            atributos.addAttribute("idCita", idCita);
            return "redirect:/paciente/citas/cancelar";
        }
        return "redirect:/paciente/citas";
    }
}
