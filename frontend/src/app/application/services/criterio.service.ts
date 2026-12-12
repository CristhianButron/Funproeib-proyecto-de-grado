import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CriterioEvaluacionRequest, CriterioEvaluacionResponse } from '../../domain/models/evaluacion.model';
import { CriterioRepository } from '../../domain/repositories/criterio.repository';

@Injectable({ providedIn: 'root' })
export class CriterioService {
  constructor(private repositorio: CriterioRepository) {}

  listarTodos(): Observable<CriterioEvaluacionResponse[]> {
    return this.repositorio.listarTodos();
  }

  listarActivos(): Observable<CriterioEvaluacionResponse[]> {
    return this.repositorio.listarActivos();
  }

  crear(request: CriterioEvaluacionRequest): Observable<CriterioEvaluacionResponse> {
    return this.repositorio.crear(request);
  }

  actualizar(id: number, request: CriterioEvaluacionRequest): Observable<CriterioEvaluacionResponse> {
    return this.repositorio.actualizar(id, request);
  }

  cambiarActivo(id: number, activo: boolean): Observable<CriterioEvaluacionResponse> {
    return this.repositorio.cambiarActivo(id, activo);
  }

  eliminar(id: number): Observable<void> {
    return this.repositorio.eliminar(id);
  }
}
