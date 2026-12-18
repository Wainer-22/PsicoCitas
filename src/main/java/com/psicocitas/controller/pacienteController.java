package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.form.RegistroPacienteForm;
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
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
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

    private final Mensajes textos;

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
            model.addAttribute("error", textos.get("mensaje.laEspecialidadSeleccionadaYaNoEsta"));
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
            redirectAttributes.addFlashAttribute("error", textos.get("mensaje.elProfesionalSolicitadoNoEstaDisponible"));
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
            HttpSession sesion, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        synchronized (sesion) {
            if (!tokenPerfil.equals(sesion.getAttribute("tokenPerfil"))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            sesion.removeAttribute("tokenPerfil");
        }
        if (!perfil.getContrasena().equals(perfil.getConfirmacion())) {
            errores.rejectValue("confirmacion", "distintas", textos.get("mensaje.lasContrasenasDebenCoincidir"));
        }
        if (!errores.hasErrors()) {
            try {
                pacienteService.actualizarPerfil((Integer) sesion.getAttribute("idUsuario"), perfil, sesion.getId());
            } catch (pacienteService.ErrorPerfil e) {
                errores.rejectValue(e.campo, "perfil", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errores.rejectValue("correo", "duplicado", textos.get("mensaje.elCorreoYaSeEncuentraRegistrado"));
            }
        }
        if (errores.hasErrors()) {
            perfil.setContrasenaActual("");
            perfil.setContrasena("");
            perfil.setConfirmacion("");
            prepararTokenPerfil(sesion);
            return "paciente/perfil";
        }
        if (!perfil.getContrasena().isEmpty()) {
            request.changeSessionId();
        }
        sesion.setAttribute("correo", perfil.getCorreo());
        redirectAttributes.addFlashAttribute("mensaje", textos.get("mensaje.tuPerfilSeActualizoCorrectamente"));
        return "redirect:/paciente/inicio";
    }

    @GetMapping("/registro")
    public String registro(Model model, HttpSession sesion) {
        model.addAttribute("paciente", new RegistroPacienteForm());
        return formularioRegistro(sesion);
    }

    private String formularioRegistro(HttpSession sesion) {
        TokenAcceso.REGISTRO.preparar(sesion);
        return "paciente/registro";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("paciente") RegistroPacienteForm paciente,
            BindingResult bindingResult,
            @RequestParam(defaultValue = "") String contrasena,
            @RequestParam(defaultValue = "") String confirmacion,
            @RequestParam(defaultValue = "") String tokenRegistro,
            HttpSession sesion,
            Model model,
            RedirectAttributes redirectAttributes) {

        TokenAcceso.REGISTRO.consumir(sesion, tokenRegistro);
        if (bindingResult.hasErrors()) {
            return formularioRegistro(sesion);
        }

        if (!contrasena.matches("(?=.*[A-Za-z])(?=.*[0-9]).{8,}")) {
            model.addAttribute("campoError", "contrasena");
            model.addAttribute("error", textos.get("acceso.usaAlMenos8CaracteresCon"));
            return formularioRegistro(sesion);
        }

        if (!contrasena.equals(confirmacion)) {
            model.addAttribute("campoError", "confirmacion");
            model.addAttribute("error", textos.get("mensaje.lasContrasenasDebenCoincidir"));
            return formularioRegistro(sesion);
        }

        try {
            usuarioService.registrarPaciente(paciente.getNombre(), paciente.getApellidos(),
                    paciente.getCorreo(), paciente.getTelefono(), contrasena);
        } catch (IllegalArgumentException | DataIntegrityViolationException e) {
            bindingResult.rejectValue("correo", "duplicado", textos.get("mensaje.elCorreoYaSeEncuentraRegistrado"));
            return formularioRegistro(sesion);
        }

        redirectAttributes.addFlashAttribute("mensaje", textos.get("mensaje.cuentaCreadaYaPuedesIniciarSesion"));
        return "redirect:/acceso/login";
    }
}
