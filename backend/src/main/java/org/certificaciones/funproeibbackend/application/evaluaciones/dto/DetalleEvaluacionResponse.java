package org.certificaciones.funproeibbackend.application.evaluaciones.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DetalleEvaluacionResponse {
    private Long id;
    private Long idCriterio;
    private String nombreCriterio;
    private Integer puntaje;
}
