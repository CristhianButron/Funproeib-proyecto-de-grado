package org.certificaciones.funproeibbackend.repository;

import org.certificaciones.funproeibbackend.model.ListaNegra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ListaNegraRepository extends JpaRepository<ListaNegra, Long> {

    // JOIN FETCH para evitar N+1: mapToResponse siempre lee registradoPor.nombreCompleto (LAZY).
    @Query("SELECT ln FROM ListaNegra ln JOIN FETCH ln.registradoPor WHERE ln.activo = true")
    List<ListaNegra> findByActivoTrue();

    List<ListaNegra> findByCiPostulanteAndActivoTrue(String ciPostulante);

    boolean existsByCiPostulanteAndActivoTrue(String ciPostulante);
}