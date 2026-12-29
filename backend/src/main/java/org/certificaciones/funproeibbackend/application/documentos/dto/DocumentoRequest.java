package org.certificaciones.funproeibbackend.application.documentos.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class DocumentoRequest {

    @NotNull
    private Long idPostulacion;

    @NotNull
    private Long idReqDocumento;

    @NotNull
    private String rutaArchivo;

    @NotNull
    private TipoDocumento tipo;

    private String emisor;

    private LocalDate fechaEmision;
}