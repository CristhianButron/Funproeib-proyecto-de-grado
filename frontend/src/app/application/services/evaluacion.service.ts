import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { EvaluacionRequest } from '../../domain/models/criterio.model';
import { EvaluacionResponse } from '../../domain/models/evaluacion.model';
import { EvaluacionRepository } from '../../domain/repositories/evaluacion.repository';

@Injectable({ providedIn: 'root' })
export class EvaluacionService {
  constructor(private repositorio: EvaluacionRepository) {}

  evaluar(request: EvaluacionRequest): Observable<EvaluacionResponse> {
    return this.repositorio.evaluar(request);
  }

  obtenerPorPostulacion(idPostulacion: number): Observable<EvaluacionResponse> {
    return this.repositorio.obtenerPorPostulacion(idPostulacion);
  }

  actualizar(idPostulacion: number, request: EvaluacionRequest): Observable<EvaluacionResponse> {
    return this.repositorio.actualizar(idPostulacion, request);
  }
}
