import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { BeneficiarioReporte, ReporteFiltro } from '../../domain/models/reporte.model';
import { ReporteRepository } from '../../domain/repositories/reporte.repository';

@Injectable({ providedIn: 'root' })
export class ReporteService {
  constructor(private repositorio: ReporteRepository) {}

  listarBeneficiarios(filtro: ReporteFiltro): Observable<BeneficiarioReporte[]> {
    return this.repositorio.listarBeneficiarios(filtro);
  }
}
