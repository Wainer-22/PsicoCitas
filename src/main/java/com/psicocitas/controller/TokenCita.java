package com.psicocitas.controller;

import com.psicocitas.domain.cita;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// El formulario solo puede modificar la cita y el horario que vio el paciente.
record TokenCita(String valor, LocalDateTime horario) {

    static String emitir(HttpSession sesion, String accion, cita actual) {
        var clave = accion + ":" + actual.getIdCita();
        var horario = actual.getFecha().atTime(actual.getHora());
        synchronized (sesion) {
            if (sesion.getAttribute(clave) instanceof TokenCita previo && previo.horario.equals(horario)) {
                return previo.valor;
            }
            var token = new TokenCita(UUID.randomUUID().toString(), horario);
            sesion.setAttribute(clave, token);
            return token.valor;
        }
    }

    static LocalDateTime consumir(HttpSession sesion, String accion, Integer idCita, String valor) {
        var clave = accion + ":" + idCita;
        synchronized (sesion) {
            if (!(sesion.getAttribute(clave) instanceof TokenCita token) || !token.valor.equals(valor)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solicitud no autorizada");
            }
            sesion.removeAttribute(clave);
            return token.horario;
        }
    }
}
