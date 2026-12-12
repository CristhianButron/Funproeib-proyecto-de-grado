import { Observable } from 'rxjs';
import { DocumentoRequest, DocumentoResponse, ReqDocumentoResponse } from '../models/documento.model';

export abstract class DocumentoRepository {
  abstract listarRequisitos(idPrograma: number): Observable<ReqDocumentoResponse[]>;
  abstract listarPorPostulacion(idPostulacion: number): Observable<DocumentoResponse[]>;
  abstract registrar(request: DocumentoRequest): Observable<DocumentoResponse>;
  abstract subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File): Observable<DocumentoResponse>;
  abstract obtenerArchivo(idDocumento: number): Observable<Blob>;
  abstract verificar(idDocumento: number): Observable<DocumentoResponse>;
  abstract eliminar(idDocumento: number): Observable<void>;
}
