import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../../application/services/auth.service';
import { Permiso, RolUsuario } from '../../domain/models/usuario.model';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.estaAutenticado()) return true;
  router.navigate(['/login']);
  return false;
};

// Exige el rol indicado y que no tenga pendiente el cambio obligatorio de la contraseña temporal del primer ingreso.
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

// Exige rol EVALUADOR y el permiso puntual; si falta el permiso manda a Mi Perfil (sesión válida, solo falta esa sección).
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
