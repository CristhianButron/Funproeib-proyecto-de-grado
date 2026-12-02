package org.certificaciones.funproeibbackend.service.impl;

import org.certificaciones.funproeibbackend.dto.ReqDocumentoRequest;
import org.certificaciones.funproeibbackend.dto.ReqDocumentoResponse;
import org.certificaciones.funproeibbackend.exception.BusinessException;
import org.certificaciones.funproeibbackend.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.model.Programa;
import org.certificaciones.funproeibbackend.model.ReqDocumento;
import org.certificaciones.funproeibbackend.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.security.AccesoProgramaService;
import org.certificaciones.funproeibbackend.service.ReqDocumentoService;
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
    private final AccesoProgramaService accesoPrograma;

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
                .build();

        return mapToResponse(reqDocumentoRepository.save(reqDocumento));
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
        return mapToResponse(reqDocumentoRepository.save(reqDocumento));
    }

    // No se puede eliminar un requisito que ya tiene documentos subidos: se
    // perderían los archivos de postulantes que ya cumplieron. En ese caso
    // solo queda editarlo (p. ej. corregir el nombre o el tipo permitido).
    @Override
    @Transactional
    public void eliminar(Long id) {
        ReqDocumento reqDocumento = buscarReqDocumento(id);
        accesoPrograma.verificarAcceso(reqDocumento.getPrograma().getId());
        if (documentoRepository.existsByReqDocumentoId(id)) {
            throw new BusinessException("No se puede eliminar: ya hay postulantes que subieron este documento. Puedes editarlo en su lugar.");
        }
        reqDocumentoRepository.delete(reqDocumento);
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
                .build();
    }
}
