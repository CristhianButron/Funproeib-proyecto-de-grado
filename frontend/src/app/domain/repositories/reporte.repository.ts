import { Observable } from 'rxjs';
import { BeneficiarioReporte, ReporteFiltro } from '../models/reporte.model';

export abstract class ReporteRepository {
  abstract listarBeneficiarios(filtro: ReporteFiltro): Observable<BeneficiarioReporte[]>;
}
