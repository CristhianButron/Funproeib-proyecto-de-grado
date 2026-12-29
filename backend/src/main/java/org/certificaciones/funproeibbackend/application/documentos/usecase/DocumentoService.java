package org.certificaciones.funproeibbackend.application.documentos.usecase;


import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ExpedienteResponse;
import java.util.List;

public interface DocumentoService {
    DocumentoResponse registrar(DocumentoRequest request);
    DocumentoResponse subirArchivo(Long idPostulacion, Long idReqDocumento, ArchivoSubido archivo);
    ArchivoDescargable descargar(Long idDocumento);
    List<DocumentoResponse> listarPorPostulacion(Long idPostulacion);
    ArchivoDescargable descargarVersion(Long idDocumento, int numero);
    ExpedienteResponse obtenerExpediente(Long idUsuario);
    DocumentoResponse aprobar(Long idDocumento);
    DocumentoResponse observar(Long idDocumento, String motivo);
    void eliminar(Long idDocumento);
}
