import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { ReqDocumentoRequest, ReqDocumentoResponse } from '../../../domain/models/documento.model';
import { ReqDocumentoRepository } from '../../../domain/repositories/reqdoc.repository';

@Injectable()
export class ReqDocumentoHttpRepository extends ReqDocumentoRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarPorPrograma(idPrograma: number): Observable<ReqDocumentoResponse[]> {
    return this.api.get<ReqDocumentoResponse[]>(`/req-documentos/programa/${idPrograma}`);
  }

  override crear(request: ReqDocumentoRequest): Observable<ReqDocumentoResponse> {
    return this.api.post<ReqDocumentoResponse>('/req-documentos', request);
  }

  override actualizar(id: number, request: ReqDocumentoRequest): Observable<ReqDocumentoResponse> {
    return this.api.put<ReqDocumentoResponse>(`/req-documentos/${id}`, request);
  }

  // El backend rechaza esto si el requisito ya tiene documentos subidos; en ese caso solo queda editarlo.
  override eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/req-documentos/${id}`);
  }
}
