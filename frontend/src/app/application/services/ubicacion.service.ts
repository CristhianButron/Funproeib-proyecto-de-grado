import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CiudadResponse, PaisResponse } from '../../domain/models/ubicacion.model';
import { UbicacionRepository } from '../../domain/repositories/ubicacion.repository';

@Injectable({ providedIn: 'root' })
export class UbicacionService {
  constructor(private repositorio: UbicacionRepository) {}

  listarPaises(): Observable<PaisResponse[]> {
    return this.repositorio.listarPaises();
  }

  listarCiudades(idPais: number): Observable<CiudadResponse[]> {
    return this.repositorio.listarCiudades(idPais);
  }
}
