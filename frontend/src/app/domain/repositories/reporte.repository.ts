import { Observable } from 'rxjs';
import { ConfiguracionReporte, OpcionesReporte, ReporteGuardado, ReporteGuardadoRequest, TablaReporte } from '../models/reporte.model';

export abstract class ReporteRepository {
  abstract opciones(): Observable<OpcionesReporte>;
  abstract generar(configuracion: ConfiguracionReporte): Observable<TablaReporte>;
  abstract listarGuardados(): Observable<ReporteGuardado[]>;
  abstract guardar(request: ReporteGuardadoRequest): Observable<ReporteGuardado>;
  abstract actualizar(id: number, request: ReporteGuardadoRequest): Observable<ReporteGuardado>;
  abstract eliminar(id: number): Observable<void>;
}
