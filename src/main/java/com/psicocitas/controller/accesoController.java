package com.psicocitas.controller;

import com.psicocitas.config.ProjectConfig;
import org.springframework.context.i18n.LocaleContextHolder;
import com.psicocitas.service.usuarioService;
import com.psicocitas.service.SesionesUsuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequiredArgsConstructor
@RequestMapping("/acceso")
public class accesoController {

    private final usuarioService usuarioService;
    private final SesionesUsuario sesiones;

    @GetMapping("/login")
    public String login(HttpSession sesion, Model model, HttpServletRequest request) {
        if (sesion.getAttribute("idUsuario") instanceof Integer) {
            return "redirect:/acceso/inicio";
        }
        TokenAcceso.INGRESO.preparar(sesion);
        model.addAttribute("errorIngreso", request.getParameterMap().containsKey("error"));
        return "acceso/login";
    }

    @GetMapping("/inicio")
    public String inicio(HttpSession sesion) {
        // ControlAcceso comprueba la cuenta, el rol y el perfil antes de entrar aquí.
        return switch ((String) sesion.getAttribute("rol")) {
            case "ADMINISTRADOR" -> "redirect:/administrador/inicio";
            case "PSICOLOGO" -> "redirect:/psicologo/inicio";
            case "PACIENTE" -> "redirect:/paciente/inicio";
            case null, default -> {
                sesion.invalidate();
                yield "redirect:/acceso/login?error";
            }
        };
    }

    @PostMapping("/login")
    public String autenticar(@RequestParam(defaultValue = "") String correo,
            @RequestParam(defaultValue = "") String contrasena,
            @RequestParam(defaultValue = "") String tokenIngreso,
            HttpSession sesionAnterior, HttpServletRequest request) {
        TokenAcceso.INGRESO.consumir(sesionAnterior, tokenIngreso);
        var cuenta = usuarioService.autenticar(correo, contrasena);
        if (cuenta == null) {
            return "redirect:/acceso/login?error";
        }
        var idioma = LocaleContextHolder.getLocale();
        sesionAnterior.invalidate();
        HttpSession sesion = request.getSession(true);
        sesion.setAttribute(ProjectConfig.IDIOMA, idioma);
        sesion.setAttribute("idUsuario", cuenta.getIdUsuario());
        sesion.setAttribute("rol", cuenta.getRol());
        sesion.setAttribute("correo", cuenta.getCorreo());
        TokenAcceso.SALIDA.preparar(sesion);
        sesiones.registrar(sesion, cuenta.getIdUsuario());
        return "redirect:/acceso/inicio";
    }

    @PostMapping("/logout")
    public String cerrarSesion(HttpSession sesion, @RequestParam(defaultValue = "") String tokenSalida) {
        TokenAcceso.SALIDA.consumir(sesion, tokenSalida);
        boolean ingles = "en".equals(LocaleContextHolder.getLocale().getLanguage());
        sesion.invalidate();
        return "redirect:/acceso/login?logout" + (ingles ? "&lang=en" : "");
    }
}
