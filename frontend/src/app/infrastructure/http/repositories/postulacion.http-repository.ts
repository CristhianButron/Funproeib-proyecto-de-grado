import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { CambioEstadoResponse, PostulacionRequest, PostulacionResponse, EstadoPostulacion, EstadoAprovechamiento } from '../../../domain/models/postulacion.model';
import { PostulacionRepository } from '../../../domain/repositories/postulacion.repository';

@Injectable()
export class PostulacionHttpRepository extends PostulacionRepository {
  constructor(private api: ApiService) {
    super();
  }

  override crear(request: PostulacionRequest): Observable<PostulacionResponse> {
    return this.api.post<PostulacionResponse>('/postulaciones', request);
  }

  override obtenerPorId(id: number): Observable<PostulacionResponse> {
    return this.api.get<PostulacionResponse>(`/postulaciones/${id}`);
  }

  override listarPorUsuario(idUsuario: number): Observable<PostulacionResponse[]> {
    return this.api.get<PostulacionResponse[]>(`/postulaciones/usuario/${idUsuario}`);
  }

  override listarPorPrograma(idPrograma: number): Observable<PostulacionResponse[]> {
    return this.api.get<PostulacionResponse[]>(`/postulaciones/programa/${idPrograma}`);
  }

  // De todos los programas a la vez (la cola de pendientes por calificar en evaluaciones.ts).
  override listarPorEstado(estado: EstadoPostulacion): Observable<PostulacionResponse[]> {
    return this.api.get<PostulacionResponse[]>(`/postulaciones/estado/${estado}`);
  }

  override listarHistorial(id: number): Observable<CambioEstadoResponse[]> {
    return this.api.get<CambioEstadoResponse[]>(`/postulaciones/${id}/historial`);
  }

  override cambiarEstado(id: number, estado: EstadoPostulacion, motivo?: string): Observable<PostulacionResponse> {
    return this.api.patch<PostulacionResponse>(`/postulaciones/${id}/estado`, motivo ? { estado, motivo } : { estado });
  }

  override registrarAprovechamiento(id: number, estado: EstadoAprovechamiento): Observable<PostulacionResponse> {
    return this.api.patch<PostulacionResponse>(`/postulaciones/${id}/aprovechamiento`, { estado });
  }
}
