package org.certificaciones.funproeibbackend.infrastructure.email;

import org.certificaciones.funproeibbackend.application.port.ServidorCorreo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Optional;

// Envía correos reales solo con app.mail.enabled=true y SMTP configurado.
@Component
public class SmtpServidorCorreo implements ServidorCorreo {

    private final Optional<JavaMailSender> mailSender;
    private final boolean mailEnabled;
    private final String remitente;

    public SmtpServidorCorreo(
            Optional<JavaMailSender> mailSender,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${app.mail.remitente:no-responder@funproeib.org}") String remitente) {
        this.mailSender = mailSender;
        this.mailEnabled = mailEnabled;
        this.remitente = remitente;
    }

    @Override
    public boolean habilitado() {
        return mailEnabled && mailSender.isPresent();
    }

    @Override
    public void enviar(String destinatario, String asunto, String cuerpo) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject(asunto);
        mensaje.setText(cuerpo);
        mailSender.orElseThrow().send(mensaje);
    }
}
