package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.CriterioEvaluacion;
import org.certificaciones.funproeibbackend.domain.repository.CriterioEvaluacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto CriterioEvaluacionRepository.
public interface CriterioEvaluacionJpaRepository extends JpaRepository<CriterioEvaluacion, Long>, CriterioEvaluacionRepository {
}
