import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { BeneficiarioReporte, ReporteFiltro } from '../../../domain/models/reporte.model';
import { ReporteRepository } from '../../../domain/repositories/reporte.repository';

@Injectable()
export class ReporteHttpRepository extends ReporteRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarBeneficiarios(filtro: ReporteFiltro): Observable<BeneficiarioReporte[]> {
    const params = new URLSearchParams();
    Object.entries(filtro).forEach(([clave, valor]) => {
      if (valor !== null && valor !== undefined && valor !== '') {
        params.set(clave, String(valor));
      }
    });
    const query = params.toString();
    return this.api.get<BeneficiarioReporte[]>(`/reportes/beneficiarios${query ? '?' + query : ''}`);
  }
}
