import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../api.service';
import { CiudadResponse, PaisResponse } from '../../../domain/models/ubicacion.model';
import { UbicacionRepository } from '../../../domain/repositories/ubicacion.repository';

@Injectable()
export class UbicacionHttpRepository extends UbicacionRepository {
  constructor(private api: ApiService) {
    super();
  }

  override listarPaises(): Observable<PaisResponse[]> {
    return this.api.get<PaisResponse[]>('/ubicaciones/paises');
  }

  override listarCiudades(idPais: number): Observable<CiudadResponse[]> {
    return this.api.get<CiudadResponse[]>(`/ubicaciones/paises/${idPais}/ciudades`);
  }
}
