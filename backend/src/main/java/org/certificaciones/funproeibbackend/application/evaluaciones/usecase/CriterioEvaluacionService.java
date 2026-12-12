package org.certificaciones.funproeibbackend.application.evaluaciones.usecase;


import org.certificaciones.funproeibbackend.application.evaluaciones.dto.CriterioEvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.CriterioEvaluacionResponse;
import java.util.List;

public interface CriterioEvaluacionService {
    List<CriterioEvaluacionResponse> listarTodos();
    List<CriterioEvaluacionResponse> listarActivos();
    CriterioEvaluacionResponse crear(CriterioEvaluacionRequest request);
    CriterioEvaluacionResponse actualizar(Long id, CriterioEvaluacionRequest request);
    CriterioEvaluacionResponse cambiarActivo(Long id, boolean activo);
    void eliminar(Long id);
}
