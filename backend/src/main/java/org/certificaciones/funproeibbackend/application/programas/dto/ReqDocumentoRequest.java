package org.certificaciones.funproeibbackend.application.programas.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ReqDocumentoRequest {

    @NotNull
    private Long idPrograma;

    @NotBlank
    @Size(max = 150)
    private String nombreDocumento;

    @Size(max = 255)
    private String descripcion;

    private Boolean obligatorio = true;

    @NotNull
    private TipoDocumento tipoPermitido;

    // Null = sin clasificar.
    private CategoriaDocumento categoria;
}