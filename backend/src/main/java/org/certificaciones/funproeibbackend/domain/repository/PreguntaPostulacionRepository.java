package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import java.util.List;

public interface PreguntaPostulacionRepository extends RepositorioBase<PreguntaPostulacion, Long> {

    List<PreguntaPostulacion> findByProgramaIdOrderByOrdenAsc(Long idPrograma);

    boolean existsByCondicionId(Long idPregunta);
}
