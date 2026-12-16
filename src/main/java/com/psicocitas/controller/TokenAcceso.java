package com.psicocitas.controller;

import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

enum TokenAcceso {
    INGRESO("tokenIngreso"),
    REGISTRO("tokenRegistro"),
    SALIDA("tokenSalida");

    private final String atributo;

    TokenAcceso(String atributo) {
        this.atributo = atributo;
    }

    // Abrir otra pestaña conserva el token hasta el primer envío válido.
    void preparar(HttpSession sesion) {
        synchronized (sesion) {
            if (sesion.getAttribute(atributo) == null) {
                sesion.setAttribute(atributo, UUID.randomUUID().toString());
            }
        }
    }

    void consumir(HttpSession sesion, String token) {
        synchronized (sesion) {
            if (token == null || !token.equals(sesion.getAttribute(atributo))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "El formulario ya no es válido. Recarga la página e inténtalo de nuevo.");
            }
            sesion.removeAttribute(atributo);
        }
    }
}
