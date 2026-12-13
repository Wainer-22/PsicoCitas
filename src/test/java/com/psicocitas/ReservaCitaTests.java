package com.psicocitas;

import com.psicocitas.repository.citaRepository;
import com.psicocitas.repository.horarioRepository;
import com.psicocitas.repository.psicologoRepository;
import com.psicocitas.repository.recordatorioRepository;
import com.psicocitas.repository.transaccionCitaRepository;
import com.psicocitas.service.reprogramacionService;
import com.psicocitas.service.reservaService;
import com.psicocitas.service.usuarioService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class ReservaCitaTests {

    @Autowired MockMvc mvc;
    @Autowired usuarioService usuarios;
    @Autowired reservaService reservas;
    @Autowired reprogramacionService reprogramaciones;
    @Autowired psicologoRepository profesionales;
    @Autowired horarioRepository horarios;
    @Autowired citaRepository citas;
    @Autowired transaccionCitaRepository transacciones;
    @Autowired recordatorioRepository recordatorios;

    private final LocalDate fecha = LocalDate.now(ZoneId.of("America/Costa_Rica"))
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(1);
    private Integer idUsuario;
    private Integer primero;
    private Integer segundo;

    @BeforeEach
    void prepararPacienteYProfesionales() {
        String correo = "paciente@example.com";
        usuarios.registrarPaciente("Ana", "Mora", correo, "88888888", "Prueba2026!");
        idUsuario = usuarios.autenticar(correo, "Prueba2026!").getIdUsuario();
        var activos = profesionales.findByActivoTrue();
        primero = activos.get(0).getIdPsicologo();
        segundo = activos.get(1).getIdPsicologo();
    }

    private MockHttpSession sesionPaciente() {
        var sesion = new MockHttpSession();
        sesion.setAttribute("idUsuario", idUsuario);
        return sesion;
    }

    private MockHttpServletRequestBuilder solicitud(MockHttpServletRequestBuilder peticion,
            MockHttpSession sesion) {
        return peticion.session(sesion).param("idPsicologo", primero.toString())
                .param("fecha", fecha.toString()).param("hora", "09:00").param("modalidad", "VIRTUAL");
    }

    private String revisar(MockHttpSession sesion) throws Exception {
        var resultado = mvc.perform(solicitud(get("/paciente/reservar/resumen"), sesion))
                .andExpect(status().isOk()).andReturn();
        String token = (String) sesion.getAttribute("tokenReserva");
        assertThat(token).isNotBlank();
        assertThat(resultado.getResponse().getContentAsString())
                .contains("name=\"tokenReserva\" value=\"" + token + "\"");
        return token;
    }

    private MockHttpServletRequestBuilder confirmar(MockHttpSession sesion) {
        return solicitud(post("/paciente/reservar/confirmar"), sesion);
    }

    @Test
    void rechazaTokenAusenteInvalidoODeOtraSesion() throws Exception {
        var sesion = sesionPaciente();
        revisar(sesion);
        String ajeno = revisar(sesionPaciente());

        mvc.perform(confirmar(sesion)).andExpect(status().isForbidden());
        mvc.perform(confirmar(sesion).param("tokenReserva", "incorrecto")).andExpect(status().isForbidden());
        mvc.perform(confirmar(sesion).param("tokenReserva", ajeno)).andExpect(status().isForbidden());
        comprobarRegistros(0);
    }

    @Test
    void confirmaUnaSolaVezConElTokenDelResumen() throws Exception {
        var sesion = sesionPaciente();
        String token = revisar(sesion);
        mvc.perform(confirmar(sesion).param("tokenReserva", token))
                .andExpect(redirectedUrl("/paciente/reservar/resultado"))
                .andExpect(flash().attributeExists("idReserva"));
        mvc.perform(confirmar(sesion).param("tokenReserva", token)).andExpect(status().isForbidden());
        comprobarRegistros(1);
    }

    private void comprobarRegistros(long cantidad) {
        assertThat(citas.count()).isEqualTo(cantidad);
        assertThat(transacciones.count()).isEqualTo(cantidad);
        assertThat(recordatorios.count()).isEqualTo(cantidad);
    }

    private void configurarSegundo(String inicio, int minutos) {
        var lunes = horarios.findByIdPsicologoOrderByIdHorarioAsc(segundo).stream()
                .filter(h -> "Lunes".equals(h.getDiaSemana())).findFirst().orElseThrow();
        lunes.setHoraInicio(LocalTime.parse(inicio));
        lunes.setDuracionSesion(minutos);
        horarios.saveAndFlush(lunes);
    }

    @ParameterizedTest
    @CsvSource({"10:00,30,PROGRAMADA", "10:40,30,CONFIRMADA", "09:30,45,REPROGRAMADA"})
    void rechazaCrucesConOtroProfesional(String inicio, int minutos, String estado) {
        var existente = reservas.reservar(idUsuario, primero, fecha, LocalTime.of(10, 0), "VIRTUAL");
        existente.setEstado(estado);
        configurarSegundo(inicio, minutos);

        assertThatIllegalArgumentException().isThrownBy(() ->
                reservas.reservar(idUsuario, segundo, fecha, LocalTime.parse(inicio), "PRESENCIAL"))
                .withMessageContaining("Ya tienes otra cita");
        comprobarRegistros(1);
    }

    @Test
    void permiteCitasContiguasConDistintosProfesionales() {
        reservas.reservar(idUsuario, primero, fecha, LocalTime.of(10, 0), "VIRTUAL");
        configurarSegundo("10:50", 30);
        reservas.reservar(idUsuario, segundo, fecha, LocalTime.of(10, 50), "VIRTUAL");
        comprobarRegistros(2);
    }

    @Test
    void unaCitaCanceladaNoBloqueaAlOtroProfesional() {
        var anterior = reservas.reservar(idUsuario, primero, fecha, LocalTime.of(10, 0), "VIRTUAL");
        anterior.setEstado("CANCELADA");
        reservas.reservar(idUsuario, segundo, fecha, LocalTime.of(10, 0), "VIRTUAL");
        assertThat(citas.count()).isEqualTo(2);
    }

    @Test
    void reprogramarNoPuedeInvadirLaCitaDeOtroProfesional() {
        reservas.reservar(idUsuario, primero, fecha, LocalTime.of(10, 0), "VIRTUAL");
        configurarSegundo("10:40", 30);
        var otra = reservas.reservar(idUsuario, segundo, fecha, LocalTime.of(12, 0), "VIRTUAL");

        assertThatIllegalArgumentException().isThrownBy(() ->
                reprogramaciones.reprogramar(idUsuario, otra.getIdCita(), fecha.atTime(12, 0),
                        fecha, LocalTime.of(10, 40))).withMessageContaining("Ya tienes otra cita");
        assertThat(otra.getHora()).isEqualTo(LocalTime.NOON);
        comprobarRegistros(2);
    }
}
