package org.certificaciones.funproeibbackend.application.documentos.dto;

import lombok.Data;

// El motivo lo valida Documento.observar(): así el mensaje es el mismo sin importar quién lo llame.
@Data
public class ObservarDocumentoRequest {
    private String motivo;
}
