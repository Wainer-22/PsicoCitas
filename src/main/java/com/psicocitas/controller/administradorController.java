package com.psicocitas.controller;

import com.psicocitas.form.UsuarioForm;
import com.psicocitas.service.administradorService;
import com.psicocitas.service.usuarioService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/administrador/usuarios")
public class administradorController {

    private final usuarioService usuarioService;
    private final administradorService administracion;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.getUsuarios());
        return "administrador/usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model, HttpSession sesion) {
        return formulario(new UsuarioForm(), model, sesion);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model, HttpSession sesion) {
        return formulario(administracion.getFormulario(id), model, sesion);
    }

    private String formulario(UsuarioForm datos, Model model, HttpSession sesion) {
        String clave = "tokenUsuario:" + datos.getIdUsuario();
        synchronized (sesion) {
            if (sesion.getAttribute(clave) == null) {
                sesion.setAttribute(clave, UUID.randomUUID().toString());
            }
            model.addAttribute("tokenUsuario", sesion.getAttribute(clave));
        }
        model.addAttribute("usuario", datos);
        model.addAttribute("edicion", datos.getIdUsuario() != null);
        model.addAttribute("especialidades", administracion.getEspecialidades());
        return "administrador/formularioUsuario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("usuario") UsuarioForm datos, BindingResult errores,
            @RequestParam(defaultValue = "") String tokenUsuario, HttpSession sesion,
            Model model, RedirectAttributes atributos) {
        String clave = "tokenUsuario:" + datos.getIdUsuario();
        synchronized (sesion) {
            if (!tokenUsuario.equals(sesion.getAttribute(clave))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            sesion.removeAttribute(clave);
        }
        boolean edicion = datos.getIdUsuario() != null;
        if (!edicion && datos.getContrasena().isEmpty()) {
            errores.rejectValue("contrasena", "obligatoria", "Ingresa la contraseña de la cuenta nueva.");
        }
        if ("PACIENTE".equals(datos.getRol()) && (datos.getTelefono() == null || datos.getTelefono().isBlank())) {
            errores.rejectValue("telefono", "obligatorio", "Ingresa el teléfono del paciente.");
        }
        if ("PSICOLOGO".equals(datos.getRol()) && datos.getIdEspecialidad() == null
                && !errores.hasFieldErrors("idEspecialidad")) {
            errores.rejectValue("idEspecialidad", "obligatoria", "Selecciona la especialidad principal.");
        }
        if (!errores.hasErrors()) {
            try {
                Integer actor = (Integer) sesion.getAttribute("idUsuario");
                administracion.guardar(actor, datos);
                if (actor.equals(datos.getIdUsuario()) && !"ADMINISTRADOR".equals(datos.getRol())) {
                    return "redirect:/acceso/login?logout";
                }
                atributos.addFlashAttribute("mensaje", edicion ? "Cuenta actualizada correctamente." : "Cuenta creada correctamente.");
                return "redirect:/administrador/usuarios";
            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                model.addAttribute("error", "No se pudo guardar. Revisa el correo y el número de colegiado.");
            }
        }
        datos.setContrasena("");
        return formulario(datos, model, sesion);
    }
}
