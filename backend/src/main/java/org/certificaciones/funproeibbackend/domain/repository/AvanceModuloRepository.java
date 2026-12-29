package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.AvanceModulo;

import java.util.List;
import java.util.Optional;

public interface AvanceModuloRepository extends RepositorioBase<AvanceModulo, Long> {

    List<AvanceModulo> findByPostulacionId(Long idPostulacion);

    List<AvanceModulo> findByPostulacionIdIn(List<Long> idsPostulaciones);

    Optional<AvanceModulo> findByPostulacionIdAndModuloId(Long idPostulacion, Long idModulo);

    boolean existsByModuloIdIn(List<Long> idsModulos);
}
