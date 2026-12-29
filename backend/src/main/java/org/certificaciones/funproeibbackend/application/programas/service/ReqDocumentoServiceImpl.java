package org.certificaciones.funproeibbackend.application.programas.service;

import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoResponse;
import org.certificaciones.funproeibbackend.application.programas.usecase.ReqDocumentoService;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReqDocumentoServiceImpl implements ReqDocumentoService {

    private final ReqDocumentoRepository reqDocumentoRepository;
    private final ProgramaRepository programaRepository;
    private final DocumentoRepository documentoRepository;
    private final AccesoPrograma accesoPrograma;
    private final PostulacionCompletitudService completitudService;

    @Override
    @Transactional
    public ReqDocumentoResponse crear(ReqDocumentoRequest request) {
        accesoPrograma.verificarAcceso(request.getIdPrograma());
        Programa programa = programaRepository.findById(request.getIdPrograma())
                .orElseThrow(() -> new ResourceNotFoundException("Programa no encontrado con id: " + request.getIdPrograma()));

        ReqDocumento reqDocumento = ReqDocumento.builder()
                .programa(programa)
                .nombreDocumento(request.getNombreDocumento())
                .descripcion(request.getDescripcion())
                .obligatorio(request.getObligatorio())
                .tipoPermitido(request.getTipoPermitido())
                .categoria(request.getCategoria())
                .build();

        ReqDocumento guardado = reqDocumentoRepository.save(reqDocumento);
        completitudService.revisarPrograma(programa.getId());
        return mapToResponse(guardado);
    }

    @Override
    @Transactional
    public ReqDocumentoResponse actualizar(Long id, ReqDocumentoRequest request) {
        ReqDocumento reqDocumento = buscarReqDocumento(id);
        accesoPrograma.verificarAcceso(reqDocumento.getPrograma().getId());
        reqDocumento.setNombreDocumento(request.getNombreDocumento());
        reqDocumento.setDescripcion(request.getDescripcion());
        reqDocumento.setObligatorio(request.getObligatorio());
        reqDocumento.setTipoPermitido(request.getTipoPermitido());
        reqDocumento.setCategoria(request.getCategoria());

        ReqDocumento guardado = reqDocumentoRepository.save(reqDocumento);
        completitudService.revisarPrograma(guardado.getPrograma().getId());
        return mapToResponse(guardado);
    }

    // No se puede eliminar un requisito con documentos ya subidos (se perderían); solo queda editarlo.
    @Override
    @Transactional
    public void eliminar(Long id) {
        ReqDocumento reqDocumento = buscarReqDocumento(id);
        accesoPrograma.verificarAcceso(reqDocumento.getPrograma().getId());
        if (documentoRepository.existsByReqDocumentoId(id)) {
            throw new BusinessException("No se puede eliminar: ya hay postulantes que subieron este documento. Puedes editarlo en su lugar.");
        }
        reqDocumentoRepository.delete(reqDocumento);
        completitudService.revisarPrograma(reqDocumento.getPrograma().getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReqDocumentoResponse> listarPorPrograma(Long idPrograma) {
        return reqDocumentoRepository.findByProgramaId(idPrograma).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private ReqDocumento buscarReqDocumento(Long id) {
        return reqDocumentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Requisito de documento no encontrado con id: " + id));
    }

    private ReqDocumentoResponse mapToResponse(ReqDocumento r) {
        return ReqDocumentoResponse.builder()
                .id(r.getId())
                .idPrograma(r.getPrograma().getId())
                .nombrePrograma(r.getPrograma().getNombre())
                .nombreDocumento(r.getNombreDocumento())
                .descripcion(r.getDescripcion())
                .obligatorio(r.getObligatorio())
                .tipoPermitido(r.getTipoPermitido())
                .categoria(r.getCategoria())
                .build();
    }
}
