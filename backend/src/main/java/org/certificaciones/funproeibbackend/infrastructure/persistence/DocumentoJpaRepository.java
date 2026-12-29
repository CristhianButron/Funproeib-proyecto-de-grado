package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Adaptador Spring Data del puerto DocumentoRepository.
public interface DocumentoJpaRepository extends JpaRepository<Documento, Long>, DocumentoRepository {

    // JOIN FETCH para evitar N+1: la respuesta siempre lee el requisito y las versiones (LAZY).
    @Override
    @Query("SELECT DISTINCT d FROM Documento d JOIN FETCH d.reqDocumento LEFT JOIN FETCH d.versiones "
            + "WHERE d.postulacion.id = :idPostulacion ORDER BY d.id")
    List<Documento> findByPostulacionId(@Param("idPostulacion") Long idPostulacion);

    @Override
    @Query("SELECT d.postulacion.id FROM Documento d WHERE d.id = :idDocumento")
    Optional<Long> buscarIdPostulacion(@Param("idDocumento") Long idDocumento);
}
