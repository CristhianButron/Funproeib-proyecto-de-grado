import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ApiService {
  // En desarrollo apunta a localhost:8080; en "ng build" se reemplaza por environment.production.ts.
  readonly base = environment.apiBaseUrl;

  constructor(private http: HttpClient) {}

  get<T>(path: string): Observable<T> {
    return this.http.get<T>(`${this.base}${path}`);
  }

  // Para archivos protegidos por JWT: un <a>/<img> normal no manda el header Authorization, hay que pedirlo por HttpClient.
  getBlob(path: string): Observable<Blob> {
    return this.http.get(`${this.base}${path}`, { responseType: 'blob' });
  }

  post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${this.base}${path}`, body);
  }

  put<T>(path: string, body: unknown): Observable<T> {
    return this.http.put<T>(`${this.base}${path}`, body);
  }

  // Un valor array (p. ej. Set<Permiso> del lado del backend) se manda repitiendo la clave, como Spring entiende @RequestParam Set<...>.
  patch<T>(path: string, params?: Record<string, string | string[]>): Observable<T> {
    const query = new URLSearchParams();
    for (const [clave, valor] of Object.entries(params ?? {})) {
      for (const v of Array.isArray(valor) ? valor : [valor]) {
        query.append(clave, v);
      }
    }
    const queryString = query.toString() ? '?' + query.toString() : '';
    return this.http.patch<T>(`${this.base}${path}${queryString}`, {});
  }

  // Para PATCH que esperan un cuerpo JSON (@RequestBody), a diferencia de patch() que manda query params.
  patchBody<T>(path: string, body: unknown): Observable<T> {
    return this.http.patch<T>(`${this.base}${path}`, body);
  }

  delete<T>(path: string): Observable<T> {
    return this.http.delete<T>(`${this.base}${path}`);
  }
}
