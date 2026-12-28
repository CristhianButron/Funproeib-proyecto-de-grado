import { Injectable } from '@angular/core';
import { UsuarioResponse } from '../../domain/models/usuario.model';
import { SesionRepository } from '../../domain/repositories/sesion.repository';

const STORAGE_KEY = 'funproeib_usuario';

@Injectable()
export class SesionLocalStorageRepository extends SesionRepository {
  override cargar(): UsuarioResponse | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) as UsuarioResponse : null;
  }

  override guardar(usuario: UsuarioResponse): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(usuario));
  }

  override limpiar(): void {
    localStorage.removeItem(STORAGE_KEY);
  }
}
