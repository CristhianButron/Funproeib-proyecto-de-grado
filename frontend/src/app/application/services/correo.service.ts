import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CorreoResponse, EstadoCorreo, ResumenCorreos } from '../../domain/models/correo.model';
import { PageResponse } from '../../domain/models/usuario.model';
import { CorreoRepository } from '../../domain/repositories/correo.repository';

@Injectable({ providedIn: 'root' })
export class CorreoService {
  constructor(private repositorio: CorreoRepository) {}

  listar(pagina: number, tamano: number, estado?: EstadoCorreo): Observable<PageResponse<CorreoResponse>> {
    return this.repositorio.listar(pagina, tamano, estado);
  }

  resumen(): Observable<ResumenCorreos> {
    return this.repositorio.resumen();
  }

  reintentar(id: number): Observable<CorreoResponse> {
    return this.repositorio.reintentar(id);
  }
}
