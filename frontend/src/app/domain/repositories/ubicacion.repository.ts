import { Observable } from 'rxjs';
import { CiudadResponse, PaisResponse } from '../models/ubicacion.model';

export abstract class UbicacionRepository {
  abstract listarPaises(): Observable<PaisResponse[]>;
  abstract listarCiudades(idPais: number): Observable<CiudadResponse[]>;
}
