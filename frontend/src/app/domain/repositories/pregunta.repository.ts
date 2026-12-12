import { Observable } from 'rxjs';
import { PreguntaRequest, PreguntaResponse, RespuestaRequest, RespuestaResponse } from '../models/pregunta.model';

export abstract class PreguntaRepository {
  abstract listarPorPrograma(idPrograma: number): Observable<PreguntaResponse[]>;
  abstract crear(request: PreguntaRequest): Observable<PreguntaResponse>;
  abstract eliminar(id: number): Observable<void>;
}

export abstract class RespuestaRepository {
  abstract listarPorPostulacion(idPostulacion: number): Observable<RespuestaResponse[]>;
  abstract guardar(request: RespuestaRequest): Observable<RespuestaResponse>;
  abstract eliminar(id: number): Observable<void>;
}
