package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Correo saliente: cuándo se reintenta, cuándo se da por fallido y cuándo se borra su contenido")
class CorreoSalienteTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 28, 10, 0);

    private CorreoSaliente correo(int intentos, LocalDateTime vence) {
        return CorreoSaliente.builder().estado(EstadoCorreo.ENVIANDO).cuerpo("secreto").intentos(intentos).vence(vence).build();
    }

    @Test
    @DisplayName("Cada fallo espera más que el anterior y tras el octavo intento se da por fallido")
    void esperasCrecientes() {
        CorreoSaliente primero = correo(1, null);
        primero.registrarFallo("sin conexión", AHORA);
        assertThat(primero.getEstado()).isEqualTo(EstadoCorreo.PENDIENTE);
        assertThat(primero.getProximoIntento()).isEqualTo(AHORA.plusMinutes(1));

        CorreoSaliente septimo = correo(7, null);
        septimo.registrarFallo("sin conexión", AHORA);
        assertThat(septimo.getProximoIntento()).isEqualTo(AHORA.plusHours(12));

        CorreoSaliente octavo = correo(8, null);
        octavo.registrarFallo("sin conexión", AHORA);
        assertThat(octavo.getEstado()).isEqualTo(EstadoCorreo.FALLIDO);
        assertThat(octavo.getProximoIntento()).isNull();
    }

    @Test
    @DisplayName("No programa un intento para cuando el enlace ya habrá vencido")
    void respetaElVencimiento() {
        CorreoSaliente c = correo(4, AHORA.plusMinutes(30));
        c.registrarFallo("sin conexión", AHORA);
        assertThat(c.getEstado()).isEqualTo(EstadoCorreo.FALLIDO);
        assertThat(c.puedeReintentarse(AHORA)).isTrue();
        assertThat(c.puedeReintentarse(AHORA.plusMinutes(30))).isFalse();
    }

    @Test
    @DisplayName("Al enviarse o vencer se borra el contenido, que puede llevar una contraseña temporal")
    void borraElContenido() {
        CorreoSaliente enviado = correo(1, null);
        enviado.confirmarEnvio(AHORA);
        assertThat(enviado.getCuerpo()).isNull();
        CorreoSaliente vencido = correo(1, AHORA);
        vencido.vencer();
        assertThat(vencido.getCuerpo()).isNull();
        assertThatThrownBy(() -> vencido.reintentar(AHORA)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Un envío interrumpido no se repite solo, pero una persona puede reintentarlo; uno enviado, nunca")
    void interrumpidoYEnviado() {
        CorreoSaliente c = correo(1, null);
        c.interrumpir();
        assertThat(c.getEstado()).isEqualTo(EstadoCorreo.FALLIDO);
        c.reintentar(AHORA);
        assertThat(c.getEstado()).isEqualTo(EstadoCorreo.PENDIENTE);
        assertThat(c.getProximoIntento()).isEqualTo(AHORA);
        c.confirmarEnvio(AHORA);
        assertThatThrownBy(() -> c.reintentar(AHORA)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Un mensaje de error muy largo se recorta en vez de impedir que se guarde")
    void recortaElError() {
        CorreoSaliente c = correo(1, null);
        c.registrarFallo("x".repeat(2000), AHORA);
        assertThat(c.getError()).hasSize(500);
    }
}
