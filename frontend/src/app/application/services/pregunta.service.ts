import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PreguntaRequest, PreguntaResponse, RespuestaRequest, RespuestaResponse } from '../../domain/models/pregunta.model';
import { PreguntaRepository, RespuestaRepository } from '../../domain/repositories/pregunta.repository';

@Injectable({ providedIn: 'root' })
export class PreguntaService {
  constructor(private repositorio: PreguntaRepository) {}

  listarPorPrograma(idPrograma: number): Observable<PreguntaResponse[]> {
    return this.repositorio.listarPorPrograma(idPrograma);
  }

  crear(request: PreguntaRequest): Observable<PreguntaResponse> {
    return this.repositorio.crear(request);
  }

  eliminar(id: number): Observable<void> {
    return this.repositorio.eliminar(id);
  }
}

@Injectable({ providedIn: 'root' })
export class RespuestaService {
  constructor(private repositorio: RespuestaRepository) {}

  listarPorPostulacion(idPostulacion: number): Observable<RespuestaResponse[]> {
    return this.repositorio.listarPorPostulacion(idPostulacion);
  }

  guardar(request: RespuestaRequest): Observable<RespuestaResponse> {
    return this.repositorio.guardar(request);
  }

  eliminar(id: number): Observable<void> {
    return this.repositorio.eliminar(id);
  }
}
