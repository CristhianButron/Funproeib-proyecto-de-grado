import { Observable } from 'rxjs';
import { CriterioEvaluacionRequest, CriterioEvaluacionResponse } from '../models/evaluacion.model';

export abstract class CriterioRepository {
  abstract listarTodos(): Observable<CriterioEvaluacionResponse[]>;
  abstract listarActivos(): Observable<CriterioEvaluacionResponse[]>;
  abstract crear(request: CriterioEvaluacionRequest): Observable<CriterioEvaluacionResponse>;
  abstract actualizar(id: number, request: CriterioEvaluacionRequest): Observable<CriterioEvaluacionResponse>;
  abstract cambiarActivo(id: number, activo: boolean): Observable<CriterioEvaluacionResponse>;
  // A diferencia de cambiarActivo(false), esto borra del todo; el backend lo rechaza si ya se usó en alguna evaluación.
  abstract eliminar(id: number): Observable<void>;
}
