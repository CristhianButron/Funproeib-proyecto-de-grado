package org.certificaciones.funproeibbackend.application.documentos.dto;

import java.time.LocalDate;

// Ambos opcionales; los valida DatosEmision.
public record DatosDocumentoRequest(String emisor, LocalDate fechaEmision) {
}
