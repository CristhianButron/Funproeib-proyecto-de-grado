package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto PreguntaPostulacionRepository.
public interface PreguntaPostulacionJpaRepository extends JpaRepository<PreguntaPostulacion, Long>, PreguntaPostulacionRepository {
}
