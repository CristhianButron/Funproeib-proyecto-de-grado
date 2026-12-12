package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.Evaluacion;
import java.util.Optional;

public interface EvaluacionRepository extends RepositorioBase<Evaluacion, Long> {

    Optional<Evaluacion> findByPostulacionId(Long idPostulacion);

    boolean existsByPostulacionId(Long idPostulacion);

    boolean existsByEvaluadorId(Long idEvaluador);
}
