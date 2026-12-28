package org.certificaciones.funproeibbackend.application.documentos.usecase;


import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import java.util.List;

public interface DocumentoService {
    DocumentoResponse registrar(DocumentoRequest request);
    DocumentoResponse subirArchivo(Long idPostulacion, Long idReqDocumento, ArchivoSubido archivo);
    ArchivoDescargable descargar(Long idDocumento);
    List<DocumentoResponse> listarPorPostulacion(Long idPostulacion);
    DocumentoResponse verificar(Long idDocumento);
    void verificarTodosDePostulacion(Long idPostulacion);
    void eliminar(Long idDocumento, boolean esAdmin);
}
