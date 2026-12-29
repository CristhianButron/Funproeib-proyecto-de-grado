package org.certificaciones.funproeibbackend.application.correos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoCorreo;

import java.time.LocalDateTime;

/**
 * @param grupo identifica de qué habla: reemplaza a otro pendiente del mismo grupo y destinatario
 * @param clave si no es null, el correo se guarda una única vez con esa clave
 * @param vence desde cuándo ya no tiene sentido enviarlo; null = nunca
 */
public record NuevoCorreo(TipoCorreo tipo, String destinatario, String asunto, String cuerpo, String grupo, String clave, LocalDateTime vence) {
}
