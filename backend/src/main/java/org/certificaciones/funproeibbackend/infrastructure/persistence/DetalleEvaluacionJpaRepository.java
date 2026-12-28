package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.DetalleEvaluacion;
import org.certificaciones.funproeibbackend.domain.repository.DetalleEvaluacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto DetalleEvaluacionRepository.
public interface DetalleEvaluacionJpaRepository extends JpaRepository<DetalleEvaluacion, Long>, DetalleEvaluacionRepository {
}
