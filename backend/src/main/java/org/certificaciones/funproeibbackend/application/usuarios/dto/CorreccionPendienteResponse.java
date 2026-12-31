package org.certificaciones.funproeibbackend.application.usuarios.dto;

import java.time.LocalDateTime;

// Lo que ve quien abre el enlace del correo: nada de sus datos personales, por si el enlace lo abre otra persona.
public record CorreccionPendienteResponse(String motivo, LocalDateTime vence) {
}
