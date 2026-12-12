import { Observable } from 'rxjs';
import { EvaluacionRequest } from '../models/criterio.model';
import { EvaluacionResponse } from '../models/evaluacion.model';

export abstract class EvaluacionRepository {
  abstract evaluar(request: EvaluacionRequest): Observable<EvaluacionResponse>;
  abstract obtenerPorPostulacion(idPostulacion: number): Observable<EvaluacionResponse>;
  // A diferencia de evaluar(), corrige una evaluación ya registrada aunque la postulación ya esté decidida.
  abstract actualizar(idPostulacion: number, request: EvaluacionRequest): Observable<EvaluacionResponse>;
}
