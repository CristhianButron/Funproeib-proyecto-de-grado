package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.Documento;
import java.util.List;
import java.util.Optional;

public interface DocumentoRepository extends RepositorioBase<Documento, Long> {

    /** Con sus versiones ya cargadas. */
    List<Documento> findByPostulacionId(Long idPostulacion);

    Optional<Documento> findByPostulacionIdAndReqDocumentoId(Long idPostulacion, Long idReqDocumento);

    /** Para bloquear la postulación antes de leer el documento. */
    Optional<Long> buscarIdPostulacion(Long idDocumento);

    boolean existsByReqDocumentoId(Long idReqDocumento);
}
