package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import java.util.List;
import java.util.Optional;

public interface CiudadRepository extends RepositorioBase<Ciudad, Long> {

    List<Ciudad> findByPaisIdOrderByNombreAsc(Long idPais);

    Optional<Ciudad> findFirstByNombreIgnoreCaseAndPaisNombreIgnoreCase(String nombre, String nombrePais);
}
