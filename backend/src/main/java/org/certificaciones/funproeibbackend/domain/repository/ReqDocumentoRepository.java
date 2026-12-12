package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import java.util.List;

public interface ReqDocumentoRepository extends RepositorioBase<ReqDocumento, Long> {

    List<ReqDocumento> findByProgramaId(Long idPrograma);

    List<ReqDocumento> findByProgramaIdAndObligatorioTrue(Long idPrograma);
}
