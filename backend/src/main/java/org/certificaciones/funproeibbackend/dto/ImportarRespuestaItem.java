package org.certificaciones.funproeibbackend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ImportarRespuestaItem {

    @NotBlank
    private String enunciado;

    private String texto;
}
