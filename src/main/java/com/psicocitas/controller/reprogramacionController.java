package com.psicocitas.controller;

import com.psicocitas.service.reprogramacionService;
import com.psicocitas.service.reservaService;
import static com.psicocitas.service.reservaService.DIAS_PERIODO;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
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
@RequestMapping("/paciente/citas/reprogramar")
public class reprogramacionController {

    private final reprogramacionService reprogramacionService;
    private final reservaService reservaService;

    @GetMapping
    public String mostrarFormulario(@SessionAttribute Integer idUsuario, @RequestParam Integer idCita,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate desde,
            HttpSession sesion, Model model, RedirectAttributes atributos) {
        try {
            var actual = reprogramacionService.obtenerCita(idUsuario, idCita);
            var hoy = LocalDate.now(ZoneId.of("America/Costa_Rica"));
            if (fecha == null) {
                fecha = desde == null ? actual.getFecha() : desde;
            }
            if (fecha.isBefore(hoy)) {
                fecha = hoy;
            }
            if (desde == null || desde.isBefore(hoy) || fecha.isBefore(desde)
                    || !fecha.isBefore(desde.plusDays(DIAS_PERIODO))) {
                desde = fecha;
            }
            var profesional = actual.getIdPsicologo();
            model.addAttribute("cita", actual);
            model.addAttribute("idioma", Locale.forLanguageTag("es-CR"));
            model.addAttribute("hoy", hoy);
            model.addAttribute("fecha", fecha);
            model.addAttribute("desde", desde);
            var anterior = desde.minusDays(DIAS_PERIODO);
            model.addAttribute("anterior", anterior.isBefore(hoy) ? hoy : anterior);
            model.addAttribute("siguiente", desde.plusDays(DIAS_PERIODO));
            model.addAttribute("dias", reservaService.consultarPeriodo(profesional, desde));
            model.addAttribute("horas", reservaService.consultarHoras(profesional, fecha));
            model.addAttribute("tokenReprogramar", TokenCita.emitir(sesion, "reprogramar", actual));
            return "paciente/reprogramar";
        } catch (IllegalArgumentException e) {
            atributos.addFlashAttribute("error", e.getMessage());
            return "redirect:/paciente/citas";
        }
    }

    @PostMapping("/confirmar")
    public String confirmarReprogramacion(@SessionAttribute Integer idUsuario, @RequestParam Integer idCita,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(iso = ISO.TIME) LocalTime hora,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate desde,
            @RequestParam(required = false) String tokenReprogramar,
            HttpSession sesion, RedirectAttributes atributos) {
        var original = TokenCita.consumir(sesion, "reprogramar", idCita, tokenReprogramar);
        try {
            reprogramacionService.reprogramar(idUsuario, idCita, original, fecha, hora);
            atributos.addFlashAttribute("idReprogramada", idCita);
            return "redirect:/paciente/citas/reprogramar/resultado";
        } catch (IllegalArgumentException e) {
            atributos.addFlashAttribute("error", e.getMessage());
            atributos.addAttribute("idCita", idCita);
            atributos.addAttribute("fecha", fecha.toString());
            if (desde != null) {
                atributos.addAttribute("desde", desde.toString());
            }
            return "redirect:/paciente/citas/reprogramar";
        }
    }

    @GetMapping("/resultado")
    public String resultado(@SessionAttribute Integer idUsuario, Model model, RedirectAttributes atributos) {
        if (!(model.getAttribute("idReprogramada") instanceof Integer idCita)) {
            return "redirect:/paciente/citas";
        }
        var paciente = reservaService.obtenerPaciente(idUsuario);
        var actual = reservaService.getCitaPaciente(idCita, paciente.getIdPaciente());
        model.addAttribute("cita", actual);
        model.addAttribute("resultado", true);
        return "paciente/reprogramar";
    }
}
