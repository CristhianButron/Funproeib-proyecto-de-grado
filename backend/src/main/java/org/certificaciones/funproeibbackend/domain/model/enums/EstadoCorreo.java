package org.certificaciones.funproeibbackend.domain.model.enums;

public enum EstadoCorreo {
    PENDIENTE,
    ENVIANDO,
    ENVIADO,
    // No se enviará solo: se agotaron los intentos, venció, o se cortó a mitad y no se sabe si salió.
    FALLIDO,
    // Quedó pendiente y otro más nuevo dice lo que vale ahora (p. ej. un segundo enlace de recuperación).
    REEMPLAZADO,
    // El envío estaba desactivado (app.mail.enabled=false): solo se escribió en el log.
    SIMULADO
}
