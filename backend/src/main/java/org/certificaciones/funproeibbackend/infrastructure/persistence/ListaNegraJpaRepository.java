package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.ListaNegra;
import org.certificaciones.funproeibbackend.domain.repository.ListaNegraRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

// Adaptador Spring Data del puerto ListaNegraRepository.
public interface ListaNegraJpaRepository extends JpaRepository<ListaNegra, Long>, ListaNegraRepository {

    // JOIN FETCH para evitar N+1: mapToResponse siempre lee registradoPor.nombreCompleto (LAZY).
    @Override
    @Query("SELECT ln FROM ListaNegra ln JOIN FETCH ln.registradoPor WHERE ln.activo = true")
    List<ListaNegra> findByActivoTrue();
}
