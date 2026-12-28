package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;

@Data
@Builder
public class DocumentoResponse {
    private Long id;
    private Long idPostulacion;
    private Long idReqDocumento;
    private String nombreReqDocumento;
    private String rutaArchivo;
    // Nombre original (sin el prefijo UUID interno); el frontend lo usa para forzar la descarga con ese nombre.
    private String nombreArchivo;
    private TipoDocumento tipo;
    private LocalDate fechaCarga;
    private Boolean verificado;
}
