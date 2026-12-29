package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.AccesoDocumento;

import java.util.Collection;
import java.util.List;

public interface AccesoDocumentoRepository extends RepositorioBase<AccesoDocumento, Long> {

    /** Los más recientes primero. */
    List<AccesoDocumento> findTop50ByIdDocumentoOrderByIdDesc(Long idDocumento);

    void deleteByIdDocumentoIn(Collection<Long> idsDocumentos);

    void deleteByIdUsuario(Long idUsuario);
}
