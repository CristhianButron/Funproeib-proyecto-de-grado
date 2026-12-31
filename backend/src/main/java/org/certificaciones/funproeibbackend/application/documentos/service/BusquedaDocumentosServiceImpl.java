package org.certificaciones.funproeibbackend.application.documentos.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.BuscarDocumentosRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoEncontradoResponse;
import org.certificaciones.funproeibbackend.application.documentos.usecase.BusquedaDocumentosService;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.FiltroDocumentos;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BusquedaDocumentosServiceImpl implements BusquedaDocumentosService {

    private static final int TAMANO_MAXIMO = 100;

    private final DocumentoRepository documentoRepository;
    private final AccesoPrograma accesoPrograma;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DocumentoEncontradoResponse> buscar(BuscarDocumentosRequest r, int pagina, int tamano) {
        if (r.fechaDesde() != null && r.fechaHasta() != null && r.fechaDesde().isAfter(r.fechaHasta())) {
            throw new BusinessException("La fecha inicial no puede ser posterior a la final");
        }
        FiltroDocumentos filtro = new FiltroDocumentos(r.texto(), r.idPrograma(), r.categoria(), r.formato(), r.estado(),
                r.fechaDesde(), r.fechaHasta(), accesoPrograma.programasPermitidos().orElse(null));
        return PageResponse.de(documentoRepository
                .buscarPaginado(filtro, Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO))
                .map(this::mapToResponse));
    }

    private DocumentoEncontradoResponse mapToResponse(Documento d) {
        Postulacion p = d.getPostulacion();
        return new DocumentoEncontradoResponse(d.getId(), d.getReqDocumento().getNombreDocumento(), d.getReqDocumento().getCategoria(),
                d.getTipo(), DocumentoServiceImpl.nombreOriginalDe(d.getTipo(), d.getRutaArchivo()),
                d.getTipo() == TipoDocumento.ENLACE ? d.getRutaArchivo() : null, d.getEmisor(), d.getFechaEmision(),
                d.getFechaCarga(), d.getVersiones().size(), d.getEstado(), p.getId(), p.getUsuario().getId(), p.getUsuario().getNombreCompleto(),
                p.getUsuario().getCi(), p.getPrograma().getNombre(), p.getPrograma().getEdicion());
    }
}
