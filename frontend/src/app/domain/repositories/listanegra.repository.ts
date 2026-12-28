import { Observable } from 'rxjs';
import { ListaNegraCandidatoResponse, ListaNegraRequest, ListaNegraResponse } from '../models/lista-negra.model';

export abstract class ListaNegraRepository {
  abstract listarActivos(): Observable<ListaNegraResponse[]>;
  abstract listarCandidatosAbandono(): Observable<ListaNegraCandidatoResponse[]>;
  abstract agregar(request: ListaNegraRequest): Observable<ListaNegraResponse>;
  abstract desactivar(id: number): Observable<ListaNegraResponse>;
}
