import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { adminGuard, authGuard, evaluadorGuard, permisoGuard, postulanteGuard } from './auth.guard';
import { AuthService } from '../../application/services/auth.service';
import { UsuarioResponse } from '../../domain/models/usuario.model';

function usuarioFake(rol: 'ADMIN' | 'POSTULANTE' | 'EVALUADOR', debeCambiarPassword = false): UsuarioResponse {
  return {
    id: 1, nombre: 'Test', apellidoPaterno: 'Usuario', nombreCompleto: 'Test Usuario',
    correo: 'x@y.com', ci: '123', rol, fechaRegistro: '2026-01-01', activo: true,
    debeCambiarPassword, genero: 'OTRO', fechaNacimiento: '1990-01-01', edad: 36,
    nivelEducativo: 'LICENCIATURA',
  };
}

describe('Guards de autenticación', () => {
  let navigate: ReturnType<typeof vi.fn>;

  function configurar(usuario: UsuarioResponse | null) {
    navigate = vi.fn();
    const authFake = {
      estaAutenticado: () => usuario !== null,
      esAdmin: () => usuario?.rol === 'ADMIN',
      esEvaluador: () => usuario?.rol === 'EVALUADOR',
      esPostulante: () => usuario?.rol === 'POSTULANTE',
      usuario: () => usuario,
      tienePermiso: (permiso: string) => usuario?.rol === 'ADMIN' || (usuario?.permisos ?? []).includes(permiso as any),
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: authFake },
        { provide: Router, useValue: { navigate } },
      ],
    });
  }

  it('authGuard deja pasar a cualquier usuario autenticado', () => {
    configurar(usuarioFake('POSTULANTE'));
    const resultado = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any));
    expect(resultado).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('authGuard redirige a /login si no hay sesión', () => {
    configurar(null);
    const resultado = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('adminGuard deja pasar a un ADMIN que no necesita cambiar contraseña', () => {
    configurar(usuarioFake('ADMIN'));
    const resultado = TestBed.runInInjectionContext(() => adminGuard({} as any, {} as any));
    expect(resultado).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('adminGuard redirige a /login si no es ADMIN', () => {
    configurar(usuarioFake('POSTULANTE'));
    const resultado = TestBed.runInInjectionContext(() => adminGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('adminGuard redirige a /cambiar-password si el ADMIN tiene contraseña temporal', () => {
    configurar(usuarioFake('ADMIN', true));
    const resultado = TestBed.runInInjectionContext(() => adminGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/cambiar-password']);
  });

  it('postulanteGuard deja pasar a un POSTULANTE que no necesita cambiar contraseña', () => {
    configurar(usuarioFake('POSTULANTE'));
    const resultado = TestBed.runInInjectionContext(() => postulanteGuard({} as any, {} as any));
    expect(resultado).toBe(true);
  });

  it('postulanteGuard redirige a /login si no es POSTULANTE', () => {
    configurar(usuarioFake('ADMIN'));
    const resultado = TestBed.runInInjectionContext(() => postulanteGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('postulanteGuard redirige a /cambiar-password si tiene contraseña temporal', () => {
    configurar(usuarioFake('POSTULANTE', true));
    const resultado = TestBed.runInInjectionContext(() => postulanteGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/cambiar-password']);
  });

  it('evaluadorGuard deja pasar a un EVALUADOR que no necesita cambiar contraseña', () => {
    configurar(usuarioFake('EVALUADOR'));
    const resultado = TestBed.runInInjectionContext(() => evaluadorGuard({} as any, {} as any));
    expect(resultado).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('evaluadorGuard redirige a /login si no es EVALUADOR', () => {
    configurar(usuarioFake('POSTULANTE'));
    const resultado = TestBed.runInInjectionContext(() => evaluadorGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('evaluadorGuard redirige a /cambiar-password si tiene contraseña temporal', () => {
    configurar(usuarioFake('EVALUADOR', true));
    const resultado = TestBed.runInInjectionContext(() => evaluadorGuard({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/cambiar-password']);
  });

  it('permisoGuard deja pasar a un EVALUADOR que tiene el permiso', () => {
    configurar({ ...usuarioFake('EVALUADOR'), permisos: ['PROGRAMAS_VER'] });
    const resultado = TestBed.runInInjectionContext(() => permisoGuard('PROGRAMAS_VER')({} as any, {} as any));
    expect(resultado).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  it('permisoGuard redirige a /evaluador/perfil si el EVALUADOR no tiene el permiso', () => {
    configurar({ ...usuarioFake('EVALUADOR'), permisos: ['POSTULANTES_VER'] });
    const resultado = TestBed.runInInjectionContext(() => permisoGuard('PROGRAMAS_VER')({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/evaluador/perfil']);
  });

  it('permisoGuard redirige a /login si no es EVALUADOR', () => {
    configurar(usuarioFake('ADMIN'));
    const resultado = TestBed.runInInjectionContext(() => permisoGuard('PROGRAMAS_VER')({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('permisoGuard redirige a /cambiar-password si el EVALUADOR tiene contraseña temporal', () => {
    configurar({ ...usuarioFake('EVALUADOR', true), permisos: ['PROGRAMAS_VER'] });
    const resultado = TestBed.runInInjectionContext(() => permisoGuard('PROGRAMAS_VER')({} as any, {} as any));
    expect(resultado).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/cambiar-password']);
  });
});
