import { Injectable, computed, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { UsuarioService } from './usuario.service';
import { SesionRepository } from '../../domain/repositories/sesion.repository';
import { CambiarPasswordObligatorioRequest, CambiarPasswordRequest, LoginRequest, Permiso, UsuarioRegistroRequest, UsuarioResponse } from '../../domain/models/usuario.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private usuarioSignal = signal<UsuarioResponse | null>(null);

  readonly usuario = this.usuarioSignal.asReadonly();
  readonly estaAutenticado = computed(() => this.usuarioSignal() !== null);
  readonly esAdmin = computed(() => this.usuarioSignal()?.rol === 'ADMIN');
  readonly esEvaluador = computed(() => this.usuarioSignal()?.rol === 'EVALUADOR');
  readonly esPostulante = computed(() => this.usuarioSignal()?.rol === 'POSTULANTE');

  constructor(
    private usuarioService: UsuarioService,
    private sesion: SesionRepository,
  ) {
    this.usuarioSignal.set(this.sesion.cargar());
  }

  // ADMIN siempre tiene todo; EVALUADOR depende de lo otorgado (UsuarioResponse.permisos, ya resueltos); POSTULANTE nunca tiene ninguno.
  tienePermiso(permiso: Permiso): boolean {
    return this.esAdmin() || (this.usuarioSignal()?.permisos ?? []).includes(permiso);
  }

  login(request: LoginRequest): Observable<UsuarioResponse> {
    return this.usuarioService.login(request).pipe(
      tap((usuario) => this.guardarSesion(usuario))
    );
  }

  registrar(request: UsuarioRegistroRequest, carnetAnverso: File, carnetReverso: File): Observable<UsuarioResponse> {
    // No inicia sesión: queda sin verificar hasta confirmar correo y que un admin verifique la identidad con el carnet.
    return this.usuarioService.registrar(request, carnetAnverso, carnetReverso);
  }

  cambiarPassword(request: CambiarPasswordRequest): Observable<void> {
    return this.usuarioService.cambiarPassword(request).pipe(
      tap(() => {
        const actual = this.usuarioSignal();
        if (actual) this.guardarSesion({ ...actual, debeCambiarPassword: false });
      })
    );
  }

  cambiarPasswordObligatorio(request: CambiarPasswordObligatorioRequest): Observable<void> {
    return this.usuarioService.cambiarPasswordObligatorio(request).pipe(
      tap(() => {
        const actual = this.usuarioSignal();
        if (actual) this.guardarSesion({ ...actual, debeCambiarPassword: false });
      })
    );
  }

  actualizarUsuarioEnSesion(usuario: UsuarioResponse): void {
    this.guardarSesion(usuario);
  }

  logout(): void {
    this.sesion.limpiar();
    this.usuarioSignal.set(null);
  }

  private guardarSesion(usuario: UsuarioResponse): void {
    // Solo login manda token; en otra respuesta hay que conservar el guardado o se perdería la sesión.
    const token = usuario.token ?? this.usuarioSignal()?.token;
    const aGuardar = { ...usuario, token };
    this.sesion.guardar(aGuardar);
    this.usuarioSignal.set(aGuardar);
  }
}
