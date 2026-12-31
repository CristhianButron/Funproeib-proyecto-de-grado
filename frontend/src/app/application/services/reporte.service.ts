import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ConfiguracionReporte, OpcionesReporte, ReporteGuardado, ReporteGuardadoRequest, TablaReporte } from '../../domain/models/reporte.model';
import { ReporteRepository } from '../../domain/repositories/reporte.repository';

@Injectable({ providedIn: 'root' })
export class ReporteService {
  constructor(private repositorio: ReporteRepository) {}

  opciones(): Observable<OpcionesReporte> {
    return this.repositorio.opciones();
  }

  generar(configuracion: ConfiguracionReporte): Observable<TablaReporte> {
    return this.repositorio.generar(configuracion);
  }

  listarGuardados(): Observable<ReporteGuardado[]> {
    return this.repositorio.listarGuardados();
  }

  guardar(request: ReporteGuardadoRequest): Observable<ReporteGuardado> {
    return this.repositorio.guardar(request);
  }

  actualizar(id: number, request: ReporteGuardadoRequest): Observable<ReporteGuardado> {
    return this.repositorio.actualizar(id, request);
  }

  eliminar(id: number): Observable<void> {
    return this.repositorio.eliminar(id);
  }
}
