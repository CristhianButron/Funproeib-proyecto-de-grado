import { MiPrograma } from '../models/seguimiento.model';

/** Ya no lo cursa: pasó su fecha de fin o ya se registró su resultado. */
export function yaRealizado(programa: MiPrograma): boolean {
  return programa.finalizado || programa.resultado !== 'PENDIENTE';
}
