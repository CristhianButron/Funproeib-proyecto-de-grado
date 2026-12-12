package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Evaluacion;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto EvaluacionRepository.
public interface EvaluacionJpaRepository extends JpaRepository<Evaluacion, Long>, EvaluacionRepository {
}
