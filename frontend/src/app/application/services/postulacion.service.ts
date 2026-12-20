import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CambioEstadoResponse, PostulacionRequest, PostulacionResponse, EstadoPostulacion, EstadoAprovechamiento } from '../../domain/models/postulacion.model';
import { PostulacionRepository } from '../../domain/repositories/postulacion.repository';

@Injectable({ providedIn: 'root' })
export class PostulacionService {
  constructor(private repositorio: PostulacionRepository) {}

  crear(request: PostulacionRequest): Observable<PostulacionResponse> {
    return this.repositorio.crear(request);
  }

  obtenerPorId(id: number): Observable<PostulacionResponse> {
    return this.repositorio.obtenerPorId(id);
  }

  listarPorUsuario(idUsuario: number): Observable<PostulacionResponse[]> {
    return this.repositorio.listarPorUsuario(idUsuario);
  }

  listarPorPrograma(idPrograma: number): Observable<PostulacionResponse[]> {
    return this.repositorio.listarPorPrograma(idPrograma);
  }

  listarPorEstado(estado: EstadoPostulacion): Observable<PostulacionResponse[]> {
    return this.repositorio.listarPorEstado(estado);
  }

  listarHistorial(id: number): Observable<CambioEstadoResponse[]> {
    return this.repositorio.listarHistorial(id);
  }

  cambiarEstado(id: number, estado: EstadoPostulacion, motivo?: string): Observable<PostulacionResponse> {
    return this.repositorio.cambiarEstado(id, estado, motivo);
  }

  registrarAprovechamiento(id: number, estado: EstadoAprovechamiento): Observable<PostulacionResponse> {
    return this.repositorio.registrarAprovechamiento(id, estado);
  }
}
