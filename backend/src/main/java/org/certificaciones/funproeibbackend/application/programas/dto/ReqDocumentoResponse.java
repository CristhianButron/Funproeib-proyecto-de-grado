package org.certificaciones.funproeibbackend.application.programas.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReqDocumentoResponse {
    private Long id;
    private Long idPrograma;
    private String nombrePrograma;
    private String nombreDocumento;
    private String descripcion;
    private Boolean obligatorio;
    private TipoDocumento tipoPermitido;
    // Null = sin clasificar.
    private CategoriaDocumento categoria;
}
