import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ReqDocumentoRequest, ReqDocumentoResponse } from '../../domain/models/documento.model';
import { ReqDocumentoRepository } from '../../domain/repositories/reqdoc.repository';

@Injectable({ providedIn: 'root' })
export class ReqDocumentoService {
  constructor(private repositorio: ReqDocumentoRepository) {}

  listarPorPrograma(idPrograma: number): Observable<ReqDocumentoResponse[]> {
    return this.repositorio.listarPorPrograma(idPrograma);
  }

  crear(request: ReqDocumentoRequest): Observable<ReqDocumentoResponse> {
    return this.repositorio.crear(request);
  }

  actualizar(id: number, request: ReqDocumentoRequest): Observable<ReqDocumentoResponse> {
    return this.repositorio.actualizar(id, request);
  }

  eliminar(id: number): Observable<void> {
    return this.repositorio.eliminar(id);
  }
}
