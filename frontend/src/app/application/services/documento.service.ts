import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DocumentoRequest, DocumentoResponse, ExpedienteResponse, ReqDocumentoResponse } from '../../domain/models/documento.model';
import { DocumentoRepository } from '../../domain/repositories/documento.repository';

@Injectable({ providedIn: 'root' })
export class DocumentoService {
  constructor(private repositorio: DocumentoRepository) {}

  listarRequisitos(idPrograma: number): Observable<ReqDocumentoResponse[]> {
    return this.repositorio.listarRequisitos(idPrograma);
  }

  listarPorPostulacion(idPostulacion: number): Observable<DocumentoResponse[]> {
    return this.repositorio.listarPorPostulacion(idPostulacion);
  }

  registrar(request: DocumentoRequest): Observable<DocumentoResponse> {
    return this.repositorio.registrar(request);
  }

  subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File): Observable<DocumentoResponse> {
    return this.repositorio.subirArchivo(idPostulacion, idReqDocumento, archivo);
  }

  obtenerVersion(idDocumento: number, numero: number): Observable<Blob> {
    return this.repositorio.obtenerVersion(idDocumento, numero);
  }

  obtenerExpediente(idUsuario: number): Observable<ExpedienteResponse> {
    return this.repositorio.obtenerExpediente(idUsuario);
  }

  aprobar(idDocumento: number): Observable<DocumentoResponse> {
    return this.repositorio.aprobar(idDocumento);
  }

  observar(idDocumento: number, motivo: string): Observable<DocumentoResponse> {
    return this.repositorio.observar(idDocumento, motivo);
  }

  eliminar(idDocumento: number): Observable<void> {
    return this.repositorio.eliminar(idDocumento);
  }
}
