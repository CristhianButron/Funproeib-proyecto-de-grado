package org.certificaciones.funproeibbackend.dto;

import org.certificaciones.funproeibbackend.model.enums.TipoDocumento;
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
    // Nombre original del archivo (sin el prefijo UUID interno), solo para
    // tipo != ENLACE; sirve para que el frontend pueda forzar la descarga
    // con el nombre con el que el postulante lo subió.
    private String nombreArchivo;
    private TipoDocumento tipo;
    private LocalDate fechaCarga;
    private Boolean verificado;
}
