package org.certificaciones.funproeibbackend.application.programas.dto;

import java.util.List;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PreguntaResponse {
    private Long id;
    private Long idPrograma;
    private String enunciado;
    private Integer orden;
    private TipoRespuesta tipo;
    private Boolean obligatoria;
    private List<String> opciones;
    private String minimo;
    private String maximo;
    private Long idPreguntaCondicion;
    private String valorCondicion;
}
