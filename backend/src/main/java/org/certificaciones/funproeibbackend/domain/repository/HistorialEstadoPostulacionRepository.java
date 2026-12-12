package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.HistorialEstadoPostulacion;

import java.util.List;

public interface HistorialEstadoPostulacionRepository extends RepositorioBase<HistorialEstadoPostulacion, Long> {

    List<HistorialEstadoPostulacion> findByPostulacionIdOrderByIdAsc(Long idPostulacion);
}
