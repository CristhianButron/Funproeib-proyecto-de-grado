package org.certificaciones.funproeibbackend.infrastructure.email;

import org.certificaciones.funproeibbackend.application.correos.dto.NuevoCorreo;
import org.certificaciones.funproeibbackend.application.correos.service.BandejaCorreos;
import org.certificaciones.funproeibbackend.application.correos.service.DespachoCorreos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailService - qué se redacta y qué se manda al servidor de correo")
class EmailServiceImplTest {

    @Mock private JavaMailSender mailSender;
    @Mock private BandejaCorreos bandeja;
    @Mock private DespachoCorreos despacho;

    private EmailServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmailServiceImpl(bandeja, despacho, Runnable::run, "http://localhost:4200");
    }

    private NuevoCorreo encolado() {
        ArgumentCaptor<NuevoCorreo> captor = ArgumentCaptor.forClass(NuevoCorreo.class);
        verify(bandeja, atLeastOnce()).encolar(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("Lo guardado se intenta enviar enseguida; lo simulado no")
    void despachaSoloLoPendiente() {
        when(bandeja.encolar(any())).thenReturn(Optional.empty(), Optional.of(8L));
        service.enviarRechazoIdentidad("ana@correo.com", "Ana");
        verifyNoInteractions(despacho);
        service.enviarRechazoIdentidad("ana@correo.com", "Ana");
        verify(despacho).despachar(8L);
    }

    @Test
    @DisplayName("Verificación y recuperación llevan su enlace y vencen junto con él")
    void enlacesConVencimiento() {
        service.enviarVerificacionCuenta("ana@correo.com", "Ana", "token-123", "Temporal123");
        NuevoCorreo verificacion = encolado();
        assertThat(verificacion.destinatario()).isEqualTo("ana@correo.com");
        assertThat(verificacion.cuerpo()).contains("http://localhost:4200/verificar-correo?token=token-123", "Temporal123");
        assertThat(verificacion.vence()).isBetween(LocalDateTime.now().plusHours(23), LocalDateTime.now().plusHours(24));

        service.enviarRecuperacionPassword("ana@correo.com", "Ana", "token-456");
        NuevoCorreo recuperacion = encolado();
        assertThat(recuperacion.cuerpo()).contains("/restablecer-password?token=token-456");
        assertThat(recuperacion.vence()).isBefore(LocalDateTime.now().plusHours(1).plusSeconds(1));
        assertThat(recuperacion.grupo()).isNotEqualTo(verificacion.grupo());
    }

    @Test
    @DisplayName("Resultado de postulación: el texto distingue aceptada de rechazada y nombra el programa")
    void enviarDecision_textoSegunResultado() {
        service.enviarDecisionPostulacion("ana@correo.com", "Ana", "Diplomado EIB", true);
        assertThat(encolado().cuerpo()).contains("ACEPTADA", "Diplomado EIB", "/portal/mis-postulaciones");
        service.enviarDecisionPostulacion("ana@correo.com", "Ana", "Diplomado EIB", false);
        assertThat(encolado().cuerpo()).contains("no fue aceptada").doesNotContain("ACEPTADA");
    }

    @Test
    @DisplayName("El recordatorio dice la fecha límite y lo que falta, y vence cuando inicia el programa")
    void recordatorio() {
        service.enviarRecordatorioPostulacion("ana@correo.com", "Ana", "Curso", LocalDate.of(2027, 1, 5), List.of("Título", "¿Por qué postulas?"), "clave-1");
        NuevoCorreo correo = encolado();
        assertThat(correo.cuerpo()).contains("05/01/2027", "- Título\n- ¿Por qué postulas?");
        assertThat(correo.clave()).isEqualTo("clave-1");
        assertThat(correo.vence()).isEqualTo(LocalDate.of(2027, 1, 5).atStartOfDay());
    }

    @Test
    @DisplayName("Solo se considera habilitado con app.mail.enabled=true y SMTP configurado")
    void servidorHabilitado() {
        assertThat(new SmtpServidorCorreo(Optional.of(mailSender), false, "r@f.org").habilitado()).isFalse();
        assertThat(new SmtpServidorCorreo(Optional.empty(), true, "r@f.org").habilitado()).isFalse();
        SmtpServidorCorreo servidor = new SmtpServidorCorreo(Optional.of(mailSender), true, "r@f.org");
        assertThat(servidor.habilitado()).isTrue();
        servidor.enviar("ana@correo.com", "Hola", "Texto");
        ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(enviado.capture());
        assertThat(enviado.getValue().getTo()).containsExactly("ana@correo.com");
        assertThat(enviado.getValue().getFrom()).isEqualTo("r@f.org");
    }
}
