import { Observable } from 'rxjs';
import { PostulacionRequest, PostulacionResponse, EstadoPostulacion, EstadoAprovechamiento } from '../models/postulacion.model';

export abstract class PostulacionRepository {
  abstract crear(request: PostulacionRequest): Observable<PostulacionResponse>;
  abstract obtenerPorId(id: number): Observable<PostulacionResponse>;
  abstract listarPorUsuario(idUsuario: number): Observable<PostulacionResponse[]>;
  abstract listarPorPrograma(idPrograma: number): Observable<PostulacionResponse[]>;
  // De todos los programas a la vez (la cola de pendientes por calificar en evaluaciones.ts).
  abstract listarPorEstado(estado: EstadoPostulacion): Observable<PostulacionResponse[]>;
  abstract cambiarEstado(id: number, estado: EstadoPostulacion, motivo?: string): Observable<PostulacionResponse>;
  abstract registrarAprovechamiento(id: number, estado: EstadoAprovechamiento): Observable<PostulacionResponse>;
}
