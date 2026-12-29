package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.RespuestaPostulacion;
import java.util.List;
import java.util.Optional;

public interface RespuestaPostulacionRepository extends RepositorioBase<RespuestaPostulacion, Long> {

    List<RespuestaPostulacion> findByPostulacionId(Long idPostulacion);

    Optional<RespuestaPostulacion> findByPostulacionIdAndPreguntaId(Long idPostulacion, Long idPregunta);

    boolean existsByPreguntaId(Long idPregunta);
}
