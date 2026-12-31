package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.Evaluacion;
import java.util.List;
import java.util.Optional;

public interface EvaluacionRepository extends RepositorioBase<Evaluacion, Long> {

    Optional<Evaluacion> findByPostulacionId(Long idPostulacion);

    List<Evaluacion> findByPostulacionIdIn(List<Long> idsPostulaciones);

    boolean existsByPostulacionId(Long idPostulacion);

    boolean existsByEvaluadorId(Long idEvaluador);
}
