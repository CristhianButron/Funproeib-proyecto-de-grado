package org.certificaciones.funproeibbackend.application.documentos.usecase;


import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.documentos.dto.AccesoDocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.DatosDocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.domain.model.enums.AccionDocumento;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ExpedienteResponse;
import java.util.List;

public interface DocumentoService {
    DocumentoResponse registrar(DocumentoRequest request);
    DocumentoResponse subirArchivo(Long idPostulacion, Long idReqDocumento, ArchivoSubido archivo, DatosDocumentoRequest datos);
    // Pedir un archivo queda registrado con la acción indicada (ver RegistroAccesosDocumento).
    ArchivoDescargable descargar(Long idDocumento, AccionDocumento accion);
    List<DocumentoResponse> listarPorPostulacion(Long idPostulacion);
    ArchivoDescargable descargarVersion(Long idDocumento, int numero, AccionDocumento accion);
    /** Un enlace se abre fuera del sistema: hay que avisar que se consultó. numero null = la versión actual. */
    void registrarConsultaDeEnlace(Long idDocumento, Integer numero);
    List<AccesoDocumentoResponse> listarAccesos(Long idDocumento);
    DocumentoResponse actualizarDatos(Long idDocumento, DatosDocumentoRequest datos);
    ExpedienteResponse obtenerExpediente(Long idUsuario);
    DocumentoResponse aprobar(Long idDocumento);
    DocumentoResponse observar(Long idDocumento, String motivo);
    void eliminar(Long idDocumento);
}
