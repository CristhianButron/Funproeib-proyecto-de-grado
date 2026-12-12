package org.certificaciones.funproeibbackend.application.comun.dto;

import lombok.Builder;
import lombok.Data;
import java.net.URI;

@Data
@Builder
public class ArchivoDescargable {
    private URI ubicacion;
    private String contentType;
    private String nombreArchivo;
}
