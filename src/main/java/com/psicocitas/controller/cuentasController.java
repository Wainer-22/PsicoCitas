package com.psicocitas.controller;

import com.psicocitas.service.Mensajes;
import com.psicocitas.repository.usuarioRepository.Cuenta;
import com.psicocitas.service.administradorService;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/administrador/cuentas")
public class cuentasController {

    private final Mensajes textos;

    private final administradorService administracion;
    private record Confirmacion(String token, Cuenta cuenta) {}

    @GetMapping
    public String listar(Model model, HttpSession sesion) {
        var cuentas = administracion.getCuentas();
        Map<Integer, String> tokens = new LinkedHashMap<>();
        synchronized (sesion) {
            for (var cuenta : cuentas) {
                String clave = "estadoCuenta:" + cuenta.id();
                if (!(sesion.getAttribute(clave) instanceof Confirmacion previa)
                        || !previa.cuenta().equals(cuenta)) {
                    sesion.setAttribute(clave, new Confirmacion(UUID.randomUUID().toString(), cuenta));
                }
                tokens.put(cuenta.id(), ((Confirmacion) sesion.getAttribute(clave)).token());
            }
        }
        model.addAttribute("cuentas", cuentas);
        model.addAttribute("tokens", tokens);
        model.addAttribute("administradores", cuentas.stream()
                .filter(c -> c.activo() && "ADMINISTRADOR".equals(c.rol())).count());
        return "administrador/cuentas";
    }

    @PostMapping("/{id}/estado")
    public String cambiar(@PathVariable Integer id, @RequestParam(defaultValue = "") String token,
            @SessionAttribute Integer idUsuario, HttpSession sesion, RedirectAttributes avisos) {
        String clave = "estadoCuenta:" + id;
        Cuenta vista;
        synchronized (sesion) {
            if (!(sesion.getAttribute(clave) instanceof Confirmacion pendiente)
                    || !pendiente.token().equals(token)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
            vista = pendiente.cuenta();
            sesion.removeAttribute(clave);
        }
        try {
            administracion.cambiarEstado(idUsuario, vista);
            if (id.equals(idUsuario)) {
                return "redirect:/acceso/login?logout";
            }
            avisos.addFlashAttribute("mensaje", textos.get(vista.activo() ? "cuenta.desactivada" : "cuenta.activada", vista.nombre()));
        } catch (IllegalArgumentException e) {
            avisos.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/administrador/cuentas";
    }
}
