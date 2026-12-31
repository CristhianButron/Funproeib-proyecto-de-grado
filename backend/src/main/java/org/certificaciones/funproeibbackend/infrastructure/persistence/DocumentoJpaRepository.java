package org.certificaciones.funproeibbackend.infrastructure.persistence;

import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.FiltroDocumentos;
import org.certificaciones.funproeibbackend.domain.model.Pagina;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Adaptador Spring Data del puerto DocumentoRepository.
public interface DocumentoJpaRepository extends JpaRepository<Documento, Long>, JpaSpecificationExecutor<Documento>, DocumentoRepository {

    // JOIN FETCH para evitar N+1: la respuesta siempre lee el requisito y las versiones (LAZY).
    @Override
    @Query("SELECT DISTINCT d FROM Documento d JOIN FETCH d.reqDocumento LEFT JOIN FETCH d.versiones "
            + "WHERE d.postulacion.id = :idPostulacion ORDER BY d.id")
    List<Documento> findByPostulacionId(@Param("idPostulacion") Long idPostulacion);

    @Override
    @Query("SELECT d.postulacion.id FROM Documento d WHERE d.id = :idDocumento")
    Optional<Long> buscarIdPostulacion(@Param("idDocumento") Long idDocumento);

    @Override
    @EntityGraph(attributePaths = {"reqDocumento", "postulacion.usuario", "postulacion.programa"})
    Page<Documento> findAll(Specification<Documento> condiciones, Pageable pageable);

    // El id desempata las cargas del mismo día: sin un orden fijo, un documento podría repetirse entre páginas.
    @Override
    default Pagina<Documento> buscarPaginado(FiltroDocumentos filtro, int pagina, int tamano) {
        Page<Documento> page = findAll(BusquedaDocumentos.con(filtro), PageRequest.of(pagina, tamano, Sort.by("fechaCarga", "id").descending()));
        return new Pagina<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
