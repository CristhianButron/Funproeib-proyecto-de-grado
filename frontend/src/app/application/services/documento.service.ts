import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { DocumentoRequest, DocumentoResponse, ReqDocumentoResponse } from '../../domain/models/documento.model';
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

  obtenerArchivo(idDocumento: number): Observable<Blob> {
    return this.repositorio.obtenerArchivo(idDocumento);
  }

  verificar(idDocumento: number): Observable<DocumentoResponse> {
    return this.repositorio.verificar(idDocumento);
  }

  eliminar(idDocumento: number): Observable<void> {
    return this.repositorio.eliminar(idDocumento);
  }
}
