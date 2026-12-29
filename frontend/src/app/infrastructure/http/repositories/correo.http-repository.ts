import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { CorreoResponse, EstadoCorreo, ResumenCorreos } from '../../../domain/models/correo.model';
import { PageResponse } from '../../../domain/models/usuario.model';
import { CorreoRepository } from '../../../domain/repositories/correo.repository';

@Injectable()
export class CorreoHttpRepository extends CorreoRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listar(pagina: number, tamano: number, estado?: EstadoCorreo): Observable<PageResponse<CorreoResponse>> {
    const query = new URLSearchParams({ pagina: String(pagina), tamano: String(tamano) });
    if (estado) query.set('estado', estado);
    return this.api.get<PageResponse<CorreoResponse>>(`/correos?${query.toString()}`);
  }

  override resumen(): Observable<ResumenCorreos> {
    return this.api.get<ResumenCorreos>('/correos/resumen');
  }

  override reintentar(id: number): Observable<CorreoResponse> {
    return this.api.post<CorreoResponse>(`/correos/${id}/reintentar`, {});
  }
}
