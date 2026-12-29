package org.certificaciones.funproeibbackend.application.correos.dto;

import org.certificaciones.funproeibbackend.domain.model.CorreoSaliente;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo;

import java.time.LocalDateTime;

// Sin el cuerpo a propósito: puede llevar contraseñas temporales o enlaces de acceso, que ni un administrador debe leer.
public record CorreoResponse(Long id, TipoCorreo tipo, String destinatario, String asunto, EstadoCorreo estado, int intentos,
                             LocalDateTime creado, LocalDateTime ultimoIntento, LocalDateTime proximoIntento, LocalDateTime enviado,
                             String error, boolean puedeReintentarse) {

    public static CorreoResponse de(CorreoSaliente c) {
        return new CorreoResponse(c.getId(), c.getTipo(), c.getDestinatario(), c.getAsunto(), c.getEstado(), c.getIntentos(),
                c.getCreado(), c.getUltimoIntento(), c.getProximoIntento(), c.getEnviado(), c.getError(),
                c.puedeReintentarse(LocalDateTime.now()));
    }
}
