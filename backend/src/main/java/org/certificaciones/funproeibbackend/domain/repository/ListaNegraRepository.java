package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.ListaNegra;
import java.util.List;

public interface ListaNegraRepository extends RepositorioBase<ListaNegra, Long> {

    List<ListaNegra> findByActivoTrue();

    List<ListaNegra> findByCiPostulanteAndActivoTrue(String ciPostulante);

    boolean existsByCiPostulanteAndActivoTrue(String ciPostulante);
}
