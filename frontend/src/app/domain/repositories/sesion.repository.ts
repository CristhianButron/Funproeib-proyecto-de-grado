import { UsuarioResponse } from '../models/usuario.model';

/** Dónde se conserva la sesión iniciada entre recargas del navegador. */
export abstract class SesionRepository {
  abstract cargar(): UsuarioResponse | null;
  abstract guardar(usuario: UsuarioResponse): void;
  abstract limpiar(): void;
}
