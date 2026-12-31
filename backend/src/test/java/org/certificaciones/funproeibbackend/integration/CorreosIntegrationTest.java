package org.certificaciones.funproeibbackend.integration;

import org.certificaciones.funproeibbackend.application.correos.service.BandejaCorreos;
import org.certificaciones.funproeibbackend.application.correos.service.DespachoCorreos;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.port.ServidorCorreo;
import org.certificaciones.funproeibbackend.domain.model.CorreoSaliente;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.CorreoSalienteRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Sin @Transactional: lo que se prueba es justamente lo que queda guardado entre transacciones. Cada prueba borra lo suyo.
@SpringBootTest(properties = "app.mail.revision-ms=3600000")
@ActiveProfiles("integration")
@DisplayName("Integración: correos con el servicio caído, reintentos y sin duplicados")
class CorreosIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private EmailService emailService;
    @Autowired private BandejaCorreos bandeja;
    @Autowired private DespachoCorreos despacho;
    @Autowired private CorreoSalienteRepository correoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TransactionTemplate transaccion;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwtService;
    @MockitoBean private ServidorCorreo servidor;

    private final String destinatario = "correo." + System.nanoTime() + "@test.com";

    @BeforeEach
    void setUp() {
        when(servidor.habilitado()).thenReturn(true);
    }

    @AfterEach
    void limpiar() {
        jdbc.update("DELETE FROM correo_saliente WHERE destinatario = ?", destinatario);
    }

    private void caido() {
        doThrow(new MailSendException("Servicio caído")).when(servidor).enviar(any(), any(), any());
    }

    private void recuperado() {
        doNothing().when(servidor).enviar(any(), any(), any());
    }

    private CorreoSaliente ultimo() {
        return correoRepository.findById(jdbc.queryForObject(
                "SELECT max(id_correo) FROM correo_saliente WHERE destinatario = ?", Long.class, destinatario)).orElseThrow();
    }

    private void esperarEstado(EstadoCorreo estado) throws InterruptedException {
        // Una sola lectura por vuelta: entre dos, el envío en segundo plano puede cambiar el estado.
        CorreoSaliente correo = ultimo();
        for (int i = 0; i < 100 && (correo.getEstado() != estado || correo.getIntentos() == 0); i++) {
            Thread.sleep(50);
            correo = ultimo();
        }
        assertThat(correo.getEstado()).isEqualTo(estado);
    }

    private void adelantarReloj() {
        jdbc.update("UPDATE correo_saliente SET proximo_intento = now() - interval '1 day' WHERE destinatario = ? AND proximo_intento IS NOT NULL", destinatario);
    }

    @Test
    @DisplayName("Con el servicio caído no se pierde, y al recuperarse sale solo, una única vez")
    void caidaYRecuperacion() throws Exception {
        caido();
        emailService.enviarDecisionPostulacion(destinatario, "Ana", "Curso", true);
        esperarEstado(EstadoCorreo.PENDIENTE);
        assertThat(ultimo().getError()).contains("Servicio caído");
        assertThat(ultimo().getCuerpo()).contains("ACEPTADA");

        recuperado();
        despacho.despacharPendientes();
        verify(servidor, times(1)).enviar(eq(destinatario), any(), any()); // todavía no le toca

        adelantarReloj();
        despacho.despacharPendientes();
        despacho.despacharPendientes();
        verify(servidor, times(2)).enviar(eq(destinatario), any(), any()); // el fallido y el bueno
        assertThat(ultimo().getEstado()).isEqualTo(EstadoCorreo.ENVIADO);
        assertThat(ultimo().getCuerpo()).isNull();
    }

    @Test
    @DisplayName("Ocho procesos a la vez envían el mismo correo una sola vez")
    void simultaneos() {
        Long id = bandeja.encolar(new org.certificaciones.funproeibbackend.application.correos.dto.NuevoCorreo(
                org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo.CUENTA_CREADA, destinatario, "Asunto", "Texto", "g", null, null)).orElseThrow();
        CompletableFuture.allOf(IntStream.range(0, 8).mapToObj(i -> CompletableFuture.runAsync(() -> despacho.despachar(id)))
                .toArray(CompletableFuture[]::new)).join();
        verify(servidor, times(1)).enviar(eq(destinatario), any(), any());
    }

    @Test
    @DisplayName("Si la operación se deshace, no queda correo ni se envía")
    void operacionDeshecha() {
        assertThatThrownBy(() -> transaccion.executeWithoutResult(t -> {
            emailService.enviarRechazoIdentidad(destinatario, "Ana");
            throw new IllegalStateException("algo falló después");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM correo_saliente WHERE destinatario = ?", Integer.class, destinatario)).isZero();
        verify(servidor, never()).enviar(any(), any(), any());
    }

    @Test
    @DisplayName("Un segundo enlace reemplaza al que seguía pendiente, y un recordatorio con la misma clave no se repite")
    void reemplazoYClaveUnica() throws Exception {
        caido();
        emailService.enviarRecuperacionPassword(destinatario, "Ana", "viejo");
        esperarEstado(EstadoCorreo.PENDIENTE);
        emailService.enviarRecuperacionPassword(destinatario, "Ana", "nuevo");
        esperarEstado(EstadoCorreo.PENDIENTE);
        assertThat(jdbc.queryForList("SELECT estado FROM correo_saliente WHERE destinatario = ? ORDER BY id_correo", String.class, destinatario))
                .containsExactly("REEMPLAZADO", "PENDIENTE");
        assertThat(ultimo().getCuerpo()).contains("nuevo");

        for (int i = 0; i < 2; i++) {
            emailService.enviarRecordatorioPostulacion(destinatario, "Ana", "Curso", LocalDate.now().plusDays(5), List.of("Título"), destinatario);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM correo_saliente WHERE clave = ?", Integer.class, destinatario)).isEqualTo(1);
    }

    @Test
    @DisplayName("Un envío cortado a mitad no se repite solo: queda fallido para que decida una persona")
    void envioInterrumpido() {
        bandeja.encolar(new org.certificaciones.funproeibbackend.application.correos.dto.NuevoCorreo(
                org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo.CUENTA_CREADA, destinatario, "Asunto", "Texto", "g", null, null));
        jdbc.update("UPDATE correo_saliente SET estado = 'ENVIANDO', intentos = 1, ultimo_intento = now() - interval '2 days' WHERE destinatario = ?", destinatario);
        despacho.despacharPendientes();
        verify(servidor, never()).enviar(any(), any(), any());
        assertThat(ultimo().getEstado()).isEqualTo(EstadoCorreo.FALLIDO);
        assertThat(ultimo().getError()).contains("no se sabe si llegó");
    }

    @Test
    @DisplayName("Con el envío desactivado queda como simulado, sin contenido, y no sale al activarlo")
    void simulado() {
        when(servidor.habilitado()).thenReturn(false);
        emailService.enviarVerificacionCuenta(destinatario, "Ana", "token", "Temporal1");
        assertThat(ultimo().getEstado()).isEqualTo(EstadoCorreo.SIMULADO);
        assertThat(ultimo().getCuerpo()).isNull();
        when(servidor.habilitado()).thenReturn(true);
        despacho.despacharPendientes();
        verify(servidor, never()).enviar(any(), any(), any());
    }

    @Test
    @DisplayName("El administrador lista y reintenta sin ver el contenido; otra persona no entra")
    void api() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        Usuario cuenta = usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow();
        String admin = "Bearer " + jwtService.generarToken(cuenta.getId(), RolUsuario.ADMIN, Set.of(), Set.of());
        String postulante = "Bearer " + jwtService.generarToken(cuenta.getId(), RolUsuario.POSTULANTE, Set.of(), Set.of());

        bandeja.encolar(new org.certificaciones.funproeibbackend.application.correos.dto.NuevoCorreo(
                org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo.CUENTA_CREADA, destinatario, "Asunto", "Clave secreta", "g", null, null));
        Long id = ultimo().getId();
        mvc.perform(post("/api/correos/{id}/reintentar", id).header("Authorization", admin)).andExpect(status().isUnprocessableEntity());
        jdbc.update("UPDATE correo_saliente SET estado = 'FALLIDO', proximo_intento = null WHERE id_correo = ?", id);

        mvc.perform(get("/api/correos").param("estado", "FALLIDO").header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[0].destinatario", is(destinatario))).andExpect(jsonPath("$.contenido[0].puedeReintentarse", is(true)))
                .andExpect(content().string(not(containsString("Clave secreta"))));
        mvc.perform(get("/api/correos/resumen").header("Authorization", admin)).andExpect(jsonPath("$.FALLIDO", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.ENVIANDO", notNullValue()));
        mvc.perform(post("/api/correos/{id}/reintentar", id).header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("PENDIENTE")));
        mvc.perform(get("/api/correos").header("Authorization", postulante)).andExpect(status().isForbidden());
        mvc.perform(post("/api/correos/{id}/reintentar", id).header("Authorization", postulante)).andExpect(status().isForbidden());
    }
}
