import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import {
  AccesoDocumento, AccionDocumento, DatosDocumento, DocumentoEncontrado, DocumentoRequest, DocumentoResponse, ExpedienteResponse, FiltroDocumentos, ReqDocumentoResponse,
} from '../../../domain/models/documento.model';
import { PageResponse } from '../../../domain/models/usuario.model';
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

  override subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File, datos: DatosDocumento): Observable<DocumentoResponse> {
    const formData = new FormData();
    formData.append('idPostulacion', String(idPostulacion));
    formData.append('idReqDocumento', String(idReqDocumento));
    formData.append('archivo', archivo);
    if (datos.emisor) formData.append('emisor', datos.emisor);
    if (datos.fechaEmision) formData.append('fechaEmision', datos.fechaEmision);
    return this.http.post<DocumentoResponse>(`${this.api.base}/documentos/subir`, formData);
  }

  // Exige el JWT de quien lo pide; un <a href> normal no manda ese header, hay que pedirlo por HttpClient.
  override obtenerArchivo(idDocumento: number, accion: AccionDocumento, numero?: number): Observable<Blob> {
    const version = numero === undefined ? '' : `/versiones/${numero}`;
    return this.api.getBlob(`/documentos/${idDocumento}${version}/archivo?accion=${accion}`);
  }

  override registrarConsultaDeEnlace(idDocumento: number, numero?: number): Observable<void> {
    return this.api.post<void>(`/documentos/${idDocumento}/consulta${numero === undefined ? '' : `?version=${numero}`}`, {});
  }

  override listarAccesos(idDocumento: number): Observable<AccesoDocumento[]> {
    return this.api.get<AccesoDocumento[]>(`/documentos/${idDocumento}/accesos`);
  }

  override actualizarDatos(idDocumento: number, datos: DatosDocumento): Observable<DocumentoResponse> {
    return this.api.patchBody<DocumentoResponse>(`/documentos/${idDocumento}/datos`, datos);
  }

  override buscar(filtro: FiltroDocumentos, pagina: number, tamano: number): Observable<PageResponse<DocumentoEncontrado>> {
    const query = new URLSearchParams({ pagina: String(pagina), tamano: String(tamano) });
    for (const [clave, valor] of Object.entries(filtro)) {
      if (valor) query.set(clave, String(valor));
    }
    return this.api.get<PageResponse<DocumentoEncontrado>>(`/documentos/buscar?${query.toString()}`);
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
