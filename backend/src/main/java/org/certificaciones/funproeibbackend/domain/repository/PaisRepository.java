package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.Pais;
import java.util.List;

public interface PaisRepository extends RepositorioBase<Pais, Long> {

    List<Pais> findAllByOrderByNombreAsc();
}
