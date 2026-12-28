import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { PreguntaRequest, PreguntaResponse, RespuestaRequest, RespuestaResponse } from '../../../domain/models/pregunta.model';
import { PreguntaRepository, RespuestaRepository } from '../../../domain/repositories/pregunta.repository';

@Injectable()
export class PreguntaHttpRepository extends PreguntaRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarPorPrograma(idPrograma: number): Observable<PreguntaResponse[]> {
    return this.api.get<PreguntaResponse[]>(`/preguntas/programa/${idPrograma}`);
  }

  override crear(request: PreguntaRequest): Observable<PreguntaResponse> {
    return this.api.post<PreguntaResponse>('/preguntas', request);
  }

  override eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/preguntas/${id}`);
  }
}

@Injectable()
export class RespuestaHttpRepository extends RespuestaRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarPorPostulacion(idPostulacion: number): Observable<RespuestaResponse[]> {
    return this.api.get<RespuestaResponse[]>(`/respuestas/postulacion/${idPostulacion}`);
  }

  override guardar(request: RespuestaRequest): Observable<RespuestaResponse> {
    return this.api.post<RespuestaResponse>('/respuestas', request);
  }

  override eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/respuestas/${id}`);
  }
}
