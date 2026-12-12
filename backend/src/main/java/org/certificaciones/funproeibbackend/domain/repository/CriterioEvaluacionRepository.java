package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.CriterioEvaluacion;
import java.util.List;
import java.util.Optional;

public interface CriterioEvaluacionRepository extends RepositorioBase<CriterioEvaluacion, Long> {

    List<CriterioEvaluacion> findAllByOrderByOrdenAsc();

    List<CriterioEvaluacion> findByActivoTrueOrderByOrdenAsc();

    long countByActivoTrue();

    Optional<CriterioEvaluacion> findFirstByOrderByOrdenDesc();

    boolean existsByNombreCriterioIgnoreCase(String nombreCriterio);
}
