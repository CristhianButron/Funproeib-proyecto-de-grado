package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.DetalleEvaluacion;
import java.util.List;

public interface DetalleEvaluacionRepository extends RepositorioBase<DetalleEvaluacion, Long> {

    List<DetalleEvaluacion> findByEvaluacionId(Long idEvaluacion);

    boolean existsByCriterioId(Long idCriterio);
}
