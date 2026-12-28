import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { EvaluacionRequest } from '../../../domain/models/criterio.model';
import { EvaluacionResponse } from '../../../domain/models/evaluacion.model';
import { EvaluacionRepository } from '../../../domain/repositories/evaluacion.repository';

@Injectable()
export class EvaluacionHttpRepository extends EvaluacionRepository {
  constructor(private api: ApiService) {
    super();
  }

  override evaluar(request: EvaluacionRequest): Observable<EvaluacionResponse> {
    return this.api.post<EvaluacionResponse>('/evaluaciones', request);
  }

  override obtenerPorPostulacion(idPostulacion: number): Observable<EvaluacionResponse> {
    return this.api.get<EvaluacionResponse>(`/evaluaciones/postulacion/${idPostulacion}`);
  }

  // A diferencia de evaluar(), corrige una evaluación ya registrada aunque la postulación ya esté decidida.
  override actualizar(idPostulacion: number, request: EvaluacionRequest): Observable<EvaluacionResponse> {
    return this.api.put<EvaluacionResponse>(`/evaluaciones/postulacion/${idPostulacion}`, request);
  }
}
