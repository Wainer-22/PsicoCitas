package com.psicocitas.service;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Mensajes {

    private final MessageSource messageSource;

    public String get(String clave, Object... parametros) {
        return messageSource.getMessage(clave, parametros, LocaleContextHolder.getLocale());
    }

    // Los valores del catálogo y los motivos guardados conservan su idioma original.
    public String etiqueta(String valor) {
        if (valor == null) return "";
        return switch (valor.toUpperCase(Locale.ROOT)) {
            case "LUNES" -> get("dia.lunes");
            case "MARTES" -> get("dia.martes");
            case "MIÉRCOLES" -> get("dia.miercoles");
            case "JUEVES" -> get("dia.jueves");
            case "VIERNES" -> get("dia.viernes");
            case "SÁBADO" -> get("dia.sabado");
            case "DOMINGO" -> get("dia.domingo");
            case "VACACIONES" -> get("mensaje.vacaciones");
            case "PERMISO" -> get("mensaje.permiso");
            case "DÍA FERIADO" -> get("mensaje.diaFeriado");
            case "AUSENCIA PERSONAL" -> get("mensaje.ausenciaPersonal");
            case "NO PODRÉ ASISTIR" -> get("mensaje.noPodreAsistir");
            case "MOTIVOS LABORALES" -> get("mensaje.motivosLaborales");
            case "MOTIVOS DE SALUD" -> get("mensaje.motivosDeSalud");
            case "OTRO" -> get("mensaje.otro");
            case "CANCELACIÓN POR INDISPONIBILIDAD DEL PROFESIONAL" -> get("mensaje.cancelacionPorIndisponibilidadDelProfesional");
            case "CANCELACIÓN POR CAMBIO DE HORARIO DEL PROFESIONAL" -> get("mensaje.cancelacionPorCambioDeHorarioDel");
            case "CAMBIO DE DURACIÓN DE LA SESIÓN" -> get("mensaje.cambioDeDuracionDeLaSesion");
            case "FUERA DE LOS NUEVOS TURNOS" -> get("mensaje.fueraDeLosNuevosTurnos");
            case "DÍA DESACTIVADO" -> get("mensaje.diaDesactivado");
            case "DISPONIBLE" -> get("general.disponible");
            case "SIN ATENCIÓN" -> get("psicologo.sinAtencion");
            case "REALIZADAS" -> get("administrador.realizadas");
            case "CANCELADAS" -> get("administrador.canceladas");
            case "REALIZADA" -> get("general.realizada");
            case "INASISTENCIA" -> get("general.inasistencia");
            case "PROGRAMADA" -> get("mensaje.programada");
            case "CONFIRMADA" -> get("mensaje.confirmada");
            case "REPROGRAMADA" -> get("mensaje.reprogramada");
            case "EN CURSO" -> get("mensaje.enCurso");
            case "PENDIENTE DE CIERRE" -> get("mensaje.pendienteDeCierre");
            case "CANCELADA" -> get("mensaje.cancelada");
            case "BLOQUEADO" -> get("mensaje.bloqueado");
            case "CONFIRMADAS" -> get("mensaje.confirmadas");
            case "PROGRAMADAS" -> get("mensaje.programadas");
            case "REPROGRAMADAS" -> get("mensaje.reprogramadas");
            case "INASISTENCIAS" -> get("mensaje.inasistencias");
            case "TODOS LOS ESTADOS" -> get("administrador.todosLosEstados");
            case "VIRTUAL" -> get("general.virtual");
            case "PRESENCIAL" -> get("general.presencial");
            case "PENDIENTE" -> get("estado.pendiente");
            case "CANCELADO" -> get("estado.cancelado");
            case "SIMULADO" -> get("estado.simulado");
            case "ERROR" -> get("estado.error");
            case "COMPLETADA" -> get("general.realizada");
            case "MIERCOLES" -> get("dia.miercoles");
            case "SABADO" -> get("dia.sabado");
            default -> valor;
        };
    }
}
