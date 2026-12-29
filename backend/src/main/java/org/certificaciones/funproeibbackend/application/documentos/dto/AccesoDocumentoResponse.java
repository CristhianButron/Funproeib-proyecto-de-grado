package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.AccionDocumento;

import java.time.LocalDateTime;

public record AccesoDocumentoResponse(int numeroVersion, AccionDocumento accion, String nombreUsuario, LocalDateTime fecha) {
}
