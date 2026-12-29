package org.certificaciones.funproeibbackend.application.postulaciones.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RespuestaResponse {
    private Long id;
    private Long idPregunta;
    private String enunciado;
    private TipoRespuesta tipo;
    private String respuesta;
}
