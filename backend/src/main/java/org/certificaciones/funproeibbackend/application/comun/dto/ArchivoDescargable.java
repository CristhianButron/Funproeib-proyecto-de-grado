package org.certificaciones.funproeibbackend.application.comun.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ArchivoDescargable {
    // El contenido y no su ubicación: puede estar en disco o en un servicio externo.
    private byte[] contenido;
    private String contentType;
    private String nombreArchivo;
}
