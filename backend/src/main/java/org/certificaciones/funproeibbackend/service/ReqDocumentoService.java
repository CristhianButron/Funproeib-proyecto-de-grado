package org.certificaciones.funproeibbackend.service;

import org.certificaciones.funproeibbackend.dto.ReqDocumentoRequest;
import org.certificaciones.funproeibbackend.dto.ReqDocumentoResponse;

import java.util.List;

public interface ReqDocumentoService {
    ReqDocumentoResponse crear(ReqDocumentoRequest request);
    ReqDocumentoResponse actualizar(Long id, ReqDocumentoRequest request);
    void eliminar(Long id);
    List<ReqDocumentoResponse> listarPorPrograma(Long idPrograma);
}
