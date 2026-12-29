package org.certificaciones.funproeibbackend.application.documentos.usecase;

import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.BuscarDocumentosRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoEncontradoResponse;

public interface BusquedaDocumentosService {

    /** Del más nuevo al más antiguo, solo en los programas a los que tiene acceso quien busca. */
    PageResponse<DocumentoEncontradoResponse> buscar(BuscarDocumentosRequest request, int pagina, int tamano);
}
