import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { CriterioEvaluacionRequest, CriterioEvaluacionResponse } from '../../../domain/models/evaluacion.model';
import { CriterioRepository } from '../../../domain/repositories/criterio.repository';

@Injectable()
export class CriterioHttpRepository extends CriterioRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarTodos(): Observable<CriterioEvaluacionResponse[]> {
    return this.api.get<CriterioEvaluacionResponse[]>('/criterios');
  }

  override listarActivos(): Observable<CriterioEvaluacionResponse[]> {
    return this.api.get<CriterioEvaluacionResponse[]>('/criterios/activos');
  }

  override crear(request: CriterioEvaluacionRequest): Observable<CriterioEvaluacionResponse> {
    return this.api.post<CriterioEvaluacionResponse>('/criterios', request);
  }

  override actualizar(id: number, request: CriterioEvaluacionRequest): Observable<CriterioEvaluacionResponse> {
    return this.api.put<CriterioEvaluacionResponse>(`/criterios/${id}`, request);
  }

  override cambiarActivo(id: number, activo: boolean): Observable<CriterioEvaluacionResponse> {
    return this.api.patch<CriterioEvaluacionResponse>(`/criterios/${id}/activo`, { activo: String(activo) });
  }

  // A diferencia de cambiarActivo(false), esto borra del todo; el backend lo rechaza si ya se usó en alguna evaluación.
  override eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/criterios/${id}`);
  }
}
