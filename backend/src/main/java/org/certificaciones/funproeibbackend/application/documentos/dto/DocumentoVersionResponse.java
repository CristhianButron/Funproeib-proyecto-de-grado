package org.certificaciones.funproeibbackend.application.documentos.dto;

import lombok.Builder;
import lombok.Data;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class DocumentoVersionResponse {
    private int numero;
    private TipoDocumento tipo;
    // Solo para ENLACE; los archivos se piden por número de versión.
    private String enlace;
    private String nombreArchivo;
    private String emisor;
    private LocalDate fechaEmision;
    private LocalDateTime fechaCarga;
    // Null si se subió antes de que se registrara el autor.
    private String nombreAutor;
    private EstadoDocumento estado;
    private String motivo;
    // Dato interno: null cuando consulta el propio postulante.
    private String nombreRevisor;
    private LocalDateTime fechaRevision;
}
