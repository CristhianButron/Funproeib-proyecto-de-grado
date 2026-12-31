package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.ReporteGuardado;
import org.certificaciones.funproeibbackend.domain.repository.ReporteGuardadoRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

// Adaptador Spring Data del puerto ReporteGuardadoRepository.
public interface ReporteGuardadoJpaRepository extends JpaRepository<ReporteGuardado, Long>, ReporteGuardadoRepository {

    @Override
    @Query("SELECT r FROM ReporteGuardado r WHERE r.idAutor = :idUsuario OR r.compartido = true ORDER BY LOWER(r.nombre), r.id")
    List<ReporteGuardado> findVisiblesPara(@Param("idUsuario") Long idUsuario);
}
