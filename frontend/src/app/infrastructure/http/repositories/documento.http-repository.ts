import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { DocumentoRequest, DocumentoResponse, ExpedienteResponse, ReqDocumentoResponse } from '../../../domain/models/documento.model';
import { DocumentoRepository } from '../../../domain/repositories/documento.repository';

@Injectable()
export class DocumentoHttpRepository extends DocumentoRepository {
  constructor(private api: ApiService, private http: HttpClient) {
    super();
  }

  override listarRequisitos(idPrograma: number): Observable<ReqDocumentoResponse[]> {
    return this.api.get<ReqDocumentoResponse[]>(`/req-documentos/programa/${idPrograma}`);
  }

  override listarPorPostulacion(idPostulacion: number): Observable<DocumentoResponse[]> {
    return this.api.get<DocumentoResponse[]>(`/documentos/postulacion/${idPostulacion}`);
  }

  override registrar(request: DocumentoRequest): Observable<DocumentoResponse> {
    return this.api.post<DocumentoResponse>('/documentos', request);
  }

  override subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File): Observable<DocumentoResponse> {
    const formData = new FormData();
    formData.append('idPostulacion', String(idPostulacion));
    formData.append('idReqDocumento', String(idReqDocumento));
    formData.append('archivo', archivo);
    return this.http.post<DocumentoResponse>(`${this.api.base}/documentos/subir`, formData);
  }

  // Exige el JWT de quien lo pide; un <a href> normal no manda ese header, hay que pedirlo por HttpClient.
  override obtenerVersion(idDocumento: number, numero: number): Observable<Blob> {
    return this.api.getBlob(`/documentos/${idDocumento}/versiones/${numero}/archivo`);
  }

  override obtenerExpediente(idUsuario: number): Observable<ExpedienteResponse> {
    return this.api.get<ExpedienteResponse>(`/documentos/expediente/${idUsuario}`);
  }

  override aprobar(idDocumento: number): Observable<DocumentoResponse> {
    return this.api.patch<DocumentoResponse>(`/documentos/${idDocumento}/aprobar`);
  }

  override observar(idDocumento: number, motivo: string): Observable<DocumentoResponse> {
    return this.api.patchBody<DocumentoResponse>(`/documentos/${idDocumento}/observar`, { motivo });
  }

  override eliminar(idDocumento: number): Observable<void> {
    return this.api.delete<void>(`/documentos/${idDocumento}`);
  }
}
