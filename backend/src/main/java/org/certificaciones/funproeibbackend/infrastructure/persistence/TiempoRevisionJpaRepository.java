package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.TiempoRevision;
import org.certificaciones.funproeibbackend.domain.repository.TiempoRevisionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto TiempoRevisionRepository.
public interface TiempoRevisionJpaRepository extends JpaRepository<TiempoRevision, Long>, TiempoRevisionRepository {
}
