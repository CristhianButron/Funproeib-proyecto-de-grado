package org.certificaciones.funproeibbackend.application.evaluaciones.usecase;

import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionResponse;


public interface EvaluacionService {
    EvaluacionResponse evaluar(EvaluacionRequest request);
    EvaluacionResponse obtenerPorPostulacion(Long idPostulacion);
    EvaluacionResponse actualizar(Long idPostulacion, EvaluacionRequest request);
}
