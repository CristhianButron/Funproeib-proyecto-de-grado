import { Observable } from 'rxjs';
import { DocumentoRequest, DocumentoResponse, ExpedienteResponse, ReqDocumentoResponse } from '../models/documento.model';

export abstract class DocumentoRepository {
  abstract listarRequisitos(idPrograma: number): Observable<ReqDocumentoResponse[]>;
  abstract listarPorPostulacion(idPostulacion: number): Observable<DocumentoResponse[]>;
  abstract registrar(request: DocumentoRequest): Observable<DocumentoResponse>;
  abstract subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File): Observable<DocumentoResponse>;
  abstract obtenerVersion(idDocumento: number, numero: number): Observable<Blob>;
  abstract obtenerExpediente(idUsuario: number): Observable<ExpedienteResponse>;
  abstract aprobar(idDocumento: number): Observable<DocumentoResponse>;
  abstract observar(idDocumento: number, motivo: string): Observable<DocumentoResponse>;
  abstract eliminar(idDocumento: number): Observable<void>;
}
