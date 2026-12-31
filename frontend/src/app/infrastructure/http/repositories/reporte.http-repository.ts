import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { ConfiguracionReporte, OpcionesReporte, ReporteGuardado, ReporteGuardadoRequest, TablaReporte } from '../../../domain/models/reporte.model';
import { ReporteRepository } from '../../../domain/repositories/reporte.repository';

@Injectable()
export class ReporteHttpRepository extends ReporteRepository {
  constructor(private api: ApiService) {
    super();
  }

  override opciones(): Observable<OpcionesReporte> {
    return this.api.get<OpcionesReporte>('/reportes/opciones');
  }

  override generar(configuracion: ConfiguracionReporte): Observable<TablaReporte> {
    return this.api.post<TablaReporte>('/reportes/generar', configuracion);
  }

  override listarGuardados(): Observable<ReporteGuardado[]> {
    return this.api.get<ReporteGuardado[]>('/reportes/guardados');
  }

  override guardar(request: ReporteGuardadoRequest): Observable<ReporteGuardado> {
    return this.api.post<ReporteGuardado>('/reportes/guardados', request);
  }

  override actualizar(id: number, request: ReporteGuardadoRequest): Observable<ReporteGuardado> {
    return this.api.put<ReporteGuardado>(`/reportes/guardados/${id}`, request);
  }

  override eliminar(id: number): Observable<void> {
    return this.api.delete<void>(`/reportes/guardados/${id}`);
  }
}
