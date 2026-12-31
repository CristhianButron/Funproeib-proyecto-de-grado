import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AccesoDocumento, AccionDocumento, DatosDocumento, DocumentoEncontrado, DocumentoRequest, DocumentoResponse, ExpedienteResponse, FiltroDocumentos, ReqDocumentoResponse,
} from '../../domain/models/documento.model';
import { PageResponse } from '../../domain/models/usuario.model';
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

  subirArchivo(idPostulacion: number, idReqDocumento: number, archivo: File, datos: DatosDocumento): Observable<DocumentoResponse> {
    return this.repositorio.subirArchivo(idPostulacion, idReqDocumento, archivo, datos);
  }

  buscar(filtro: FiltroDocumentos, pagina: number, tamano: number): Observable<PageResponse<DocumentoEncontrado>> {
    return this.repositorio.buscar(filtro, pagina, tamano);
  }

  obtenerArchivo(idDocumento: number, accion: AccionDocumento, numero?: number): Observable<Blob> {
    return this.repositorio.obtenerArchivo(idDocumento, accion, numero);
  }

  registrarConsultaDeEnlace(idDocumento: number, numero?: number): Observable<void> {
    return this.repositorio.registrarConsultaDeEnlace(idDocumento, numero);
  }

  listarAccesos(idDocumento: number): Observable<AccesoDocumento[]> {
    return this.repositorio.listarAccesos(idDocumento);
  }

  actualizarDatos(idDocumento: number, datos: DatosDocumento): Observable<DocumentoResponse> {
    return this.repositorio.actualizarDatos(idDocumento, datos);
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
