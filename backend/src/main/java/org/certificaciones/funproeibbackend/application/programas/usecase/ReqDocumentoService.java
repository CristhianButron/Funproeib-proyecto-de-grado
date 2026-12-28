package org.certificaciones.funproeibbackend.application.programas.usecase;


import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoResponse;
import java.util.List;

public interface ReqDocumentoService {
    ReqDocumentoResponse crear(ReqDocumentoRequest request);
    ReqDocumentoResponse actualizar(Long id, ReqDocumentoRequest request);
    void eliminar(Long id);
    List<ReqDocumentoResponse> listarPorPrograma(Long idPrograma);
}
