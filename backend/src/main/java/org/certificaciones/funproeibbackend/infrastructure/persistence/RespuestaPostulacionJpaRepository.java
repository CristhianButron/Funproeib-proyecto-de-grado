package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.RespuestaPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador Spring Data del puerto RespuestaPostulacionRepository.
public interface RespuestaPostulacionJpaRepository extends JpaRepository<RespuestaPostulacion, Long>, RespuestaPostulacionRepository {
}
