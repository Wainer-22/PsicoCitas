package com.psicocitas.controller;

import com.psicocitas.domain.paciente;
import com.psicocitas.form.PerfilPacienteForm;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.server.ResponseStatusException;
import com.psicocitas.service.horarioService;
import com.psicocitas.service.pacienteService;
import com.psicocitas.service.psicologoService;
import com.psicocitas.service.reservaService;
import com.psicocitas.service.usuarioService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/paciente")
public class pacienteController {

    private final usuarioService usuarioService;
    private final pacienteService pacienteService;
    private final psicologoService psicologoService;
    private final horarioService horarioService;
    private final reservaService reservaService;

    @GetMapping("/psicologos")
    public String psicologos(@RequestParam(required = false) Integer idEspecialidad,
            HttpSession sesion, Model model) {
        reservaService.obtenerPaciente((Integer) sesion.getAttribute("idUsuario"));
        var especialidades = psicologoService.filtros();
        boolean disponible = idEspecialidad == null || especialidades.stream()
                .anyMatch(e -> e.getIdEspecialidad().equals(idEspecialidad));
        Integer filtro = disponible ? idEspecialidad : null;
        if (!disponible && !model.containsAttribute("error")) {
            model.addAttribute("error", "La especialidad seleccionada ya no está disponible. Se muestran todos los profesionales.");
        }
        model.addAttribute("especialidades", especialidades);
        model.addAttribute("filtro", filtro);
        model.addAttribute("psicologos", psicologoService.directorio(filtro));
        return "paciente/psicologos";
    }

    @GetMapping("/psicologos/perfil")
    public String perfilPsicologo(@RequestParam(required = false) Integer idPsicologo,
            @RequestParam(required = false) Integer idEspecialidad,
            HttpSession sesion, Model model, RedirectAttributes redirectAttributes) {
        reservaService.obtenerPaciente((Integer) sesion.getAttribute("idUsuario"));
        var profesional = idPsicologo == null ? null
                : psicologoService.getPsicologoActivo(idPsicologo).orElse(null);
        if (profesional == null) {
            if (idEspecialidad != null) {
                redirectAttributes.addAttribute("idEspecialidad", idEspecialidad);
            }
            redirectAttributes.addFlashAttribute("error", "El profesional solicitado no está disponible.");
            return "redirect:/paciente/psicologos";
        }
        model.addAttribute("filtro", idEspecialidad);
        model.addAttribute("profesional", profesional);
        model.addAttribute("horarios", horarioService.getHorariosActivos(idPsicologo));
        return "paciente/perfilPsicologo";
    }

    @GetMapping("/inicio")
    public String inicio(HttpSession sesion, Model model) {
        var resumen = pacienteService.getResumen((Integer) sesion.getAttribute("idUsuario"));
        model.addAttribute("resumen", resumen);
        model.addAttribute("idioma", Locale.forLanguageTag("es-CR"));
        return "paciente/inicio";
    }

    @GetMapping("/perfil")
    public String perfil(HttpSession sesion, Model model) {
        var perfil = pacienteService.getPerfil((Integer) sesion.getAttribute("idUsuario"));
        model.addAttribute("perfil", perfil);
        prepararTokenPerfil(sesion);
        return "paciente/perfil";
    }

    private void prepararTokenPerfil(HttpSession sesion) {
        synchronized (sesion) {
            if (sesion.getAttribute("tokenPerfil") == null) {
                sesion.setAttribute("tokenPerfil", UUID.randomUUID().toString());
            }
        }
    }

    @PostMapping("/perfil/guardar")
    public String guardarPerfil(@Valid @ModelAttribute("perfil") PerfilPacienteForm perfil,
            BindingResult errores, @RequestParam(defaultValue = "") String tokenPerfil,
            HttpSession sesion, RedirectAttributes redirectAttributes) {
        synchronized (sesion) {
            if (!tokenPerfil.equals(sesion.getAttribute("tokenPerfil"))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            sesion.removeAttribute("tokenPerfil");
        }
        if (!perfil.getContrasena().equals(perfil.getConfirmacion())) {
            errores.rejectValue("confirmacion", "distintas", "Las contraseñas deben coincidir.");
        }
        if (!errores.hasErrors()) {
            try {
                pacienteService.actualizarPerfil((Integer) sesion.getAttribute("idUsuario"), perfil);
            } catch (pacienteService.ErrorPerfil e) {
                errores.rejectValue(e.campo, "perfil", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errores.rejectValue("correo", "duplicado", "El correo ya se encuentra registrado.");
            }
        }
        if (errores.hasErrors()) {
            perfil.setContrasenaActual("");
            perfil.setContrasena("");
            perfil.setConfirmacion("");
            prepararTokenPerfil(sesion);
            return "paciente/perfil";
        }
        sesion.setAttribute("correo", perfil.getCorreo());
        redirectAttributes.addFlashAttribute("mensaje", "Tu perfil se actualizó correctamente.");
        return "redirect:/paciente/inicio";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("paciente", new paciente());
        return "paciente/registro";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid paciente paciente,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "") String contrasena,
            @RequestParam(defaultValue = "") String confirmacion,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "paciente/registro";
        }

        if (!contrasena.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,}")) {
            model.addAttribute("error", "Usa al menos 8 caracteres con letras y números.");
            return "paciente/registro";
        }

        if (!contrasena.equals(confirmacion)) {
            model.addAttribute("error", "Las contraseñas deben coincidir.");
            return "paciente/registro";
        }

        try {
            usuarioService.registrarPaciente(paciente.getNombre(), paciente.getApellidos(),
                    paciente.getCorreo(), paciente.getTelefono(), contrasena);
        } catch (IllegalArgumentException | DataIntegrityViolationException e) {
            model.addAttribute("error", "El correo ya se encuentra registrado.");
            return "paciente/registro";
        }

        redirectAttributes.addFlashAttribute("mensaje", "Cuenta creada. Ya puedes iniciar sesión.");
        return "redirect:/acceso/login";
    }
}
