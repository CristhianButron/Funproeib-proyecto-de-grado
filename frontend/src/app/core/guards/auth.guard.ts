import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { Permiso, RolUsuario } from '../models/usuario.model';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.estaAutenticado()) return true;
  router.navigate(['/login']);
  return false;
};

// Exige el rol indicado y, si ya inició sesión con ese rol, que no tenga
// pendiente el cambio obligatorio de la contraseña temporal del primer
// ingreso (ver UsuarioServiceImpl.debeCambiarPassword en el backend).
function roleGuard(rol: RolUsuario): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (auth.usuario()?.rol !== rol) {
      router.navigate(['/login']);
      return false;
    }
    if (auth.usuario()?.debeCambiarPassword) {
      router.navigate(['/cambiar-password']);
      return false;
    }
    return true;
  };
}

export const adminGuard: CanActivateFn = roleGuard('ADMIN');
export const postulanteGuard: CanActivateFn = roleGuard('POSTULANTE');
export const evaluadorGuard: CanActivateFn = roleGuard('EVALUADOR');

// Para las rutas hijas de /evaluador que dependen de un permiso puntual
// (ver Permiso): además de exigir el rol EVALUADOR (igual que evaluadorGuard),
// exige ese permiso. Si no lo tiene, manda a Mi Perfil (la única sección que
// nunca depende de un permiso) en vez de /login, porque la sesión sí es
// válida, solo le falta esa sección en concreto.
export function permisoGuard(permiso: Permiso): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (auth.usuario()?.rol !== 'EVALUADOR') {
      router.navigate(['/login']);
      return false;
    }
    if (auth.usuario()?.debeCambiarPassword) {
      router.navigate(['/cambiar-password']);
      return false;
    }
    if (!auth.tienePermiso(permiso)) {
      router.navigate(['/evaluador/perfil']);
      return false;
    }
    return true;
  };
}
