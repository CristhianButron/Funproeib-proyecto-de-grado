import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { ListaNegraCandidatoResponse, ListaNegraRequest, ListaNegraResponse } from '../../../domain/models/lista-negra.model';
import { ListaNegraRepository } from '../../../domain/repositories/listanegra.repository';

@Injectable()
export class ListaNegraHttpRepository extends ListaNegraRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarActivos(): Observable<ListaNegraResponse[]> {
    return this.api.get<ListaNegraResponse[]>('/lista-negra');
  }

  override listarCandidatosAbandono(): Observable<ListaNegraCandidatoResponse[]> {
    return this.api.get<ListaNegraCandidatoResponse[]>('/lista-negra/candidatos-abandono');
  }

  override agregar(request: ListaNegraRequest): Observable<ListaNegraResponse> {
    return this.api.post<ListaNegraResponse>('/lista-negra', request);
  }

  override desactivar(id: number): Observable<ListaNegraResponse> {
    return this.api.patch<ListaNegraResponse>(`/lista-negra/${id}/desactivar`);
  }
}
