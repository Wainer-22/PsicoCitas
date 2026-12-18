package com.psicocitas.service;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionBindingEvent;
import jakarta.servlet.http.HttpSessionBindingListener;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SesionesUsuario implements HttpSessionBindingListener {

    public record AccesoModificado(Integer idUsuario, String sesionConservada) {
        public AccesoModificado(Integer idUsuario) {
            this(idUsuario, null);
        }
    }

    private final ConcurrentHashMap<HttpSession, Integer> sesiones = new ConcurrentHashMap<>();

    public void registrar(HttpSession sesion, Integer idUsuario) {
        sesion.setAttribute("registroSesiones", this);
        sesiones.put(sesion, idUsuario);
    }

    @Override
    public void valueUnbound(HttpSessionBindingEvent evento) {
        sesiones.remove(evento.getSession());
    }

    // Cerrar las sesiones solo cuando el cambio se haya confirmado en la base.
    @TransactionalEventListener
    public void cerrar(AccesoModificado cambio) {
        sesiones.forEach((sesion, id) -> {
            if (id.equals(cambio.idUsuario()) && !sesion.getId().equals(cambio.sesionConservada())
                    && sesiones.remove(sesion, id)) {
                try {
                    sesion.invalidate();
                } catch (IllegalStateException ignorada) {
                    // La sesión expiró o el usuario salió durante el cambio.
                }
            }
        });
    }
}
