package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.HistorialEstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto HistorialEstadoPostulacionRepository.
public interface HistorialEstadoPostulacionJpaRepository
        extends JpaRepository<HistorialEstadoPostulacion, Long>, HistorialEstadoPostulacionRepository {
}
