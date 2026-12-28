package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.Documento;
import java.util.List;

public interface DocumentoRepository extends RepositorioBase<Documento, Long> {

    List<Documento> findByPostulacionId(Long idPostulacion);

    List<Documento> findByPostulacionIdAndVerificadoFalse(Long idPostulacion);

    boolean existsByReqDocumentoId(Long idReqDocumento);
}
