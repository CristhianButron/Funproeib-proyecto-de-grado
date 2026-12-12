import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ListaNegraCandidatoResponse, ListaNegraRequest, ListaNegraResponse } from '../../domain/models/lista-negra.model';
import { ListaNegraRepository } from '../../domain/repositories/listanegra.repository';

@Injectable({ providedIn: 'root' })
export class ListaNegraService {
  constructor(private repositorio: ListaNegraRepository) {}

  listarActivos(): Observable<ListaNegraResponse[]> {
    return this.repositorio.listarActivos();
  }

  listarCandidatosAbandono(): Observable<ListaNegraCandidatoResponse[]> {
    return this.repositorio.listarCandidatosAbandono();
  }

  agregar(request: ListaNegraRequest): Observable<ListaNegraResponse> {
    return this.repositorio.agregar(request);
  }

  desactivar(id: number): Observable<ListaNegraResponse> {
    return this.repositorio.desactivar(id);
  }
}
