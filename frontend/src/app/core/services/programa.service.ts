import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import { ProgramaRequest, ProgramaResponse } from '../models/programa.model';
import { UsuarioResponse } from '../models/usuario.model';

@Injectable({ providedIn: 'root' })
export class ProgramaService {
  constructor(private api: ApiService) {}

  listarTodos(): Observable<ProgramaResponse[]> {
    return this.api.get<ProgramaResponse[]>('/programas');
  }

  obtenerPorId(id: number): Observable<ProgramaResponse> {
    return this.api.get<ProgramaResponse>(`/programas/${id}`);
  }

  crear(request: ProgramaRequest): Observable<ProgramaResponse> {
    return this.api.post<ProgramaResponse>('/programas', request);
  }

  actualizar(id: number, request: ProgramaRequest): Observable<ProgramaResponse> {
    return this.api.put<ProgramaResponse>(`/programas/${id}`, request);
  }

  cambiarEstado(id: number, estado: string): Observable<ProgramaResponse> {
    return this.api.patch<ProgramaResponse>(`/programas/${id}/estado`, { estado });
  }

  // Quién puede ver/calificar este programa (ver AccesoProgramaService en el
  // backend): vacío es válido, significa que ningún evaluador está
  // restringido a este programa en particular (todos lo ven).
  evaluadoresAsignados(idPrograma: number): Observable<UsuarioResponse[]> {
    return this.api.get<UsuarioResponse[]>(`/programas/${idPrograma}/evaluadores-asignados`);
  }

  actualizarEvaluadoresAsignados(idPrograma: number, idsEvaluadores: number[]): Observable<void> {
    return this.api.patch<void>(`/programas/${idPrograma}/evaluadores-asignados`, { evaluadores: idsEvaluadores.map(String) });
  }
}
