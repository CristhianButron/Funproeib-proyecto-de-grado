import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../../../application/services/auth.service';

// Si el backend responde 401 con sesión activa, cierra la sesión local y manda a /login; estaAutenticado() evita disparar esto en un login fallido.
export const sesionExpiradaInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((err) => {
      if (err?.status === 401 && auth.estaAutenticado()) {
        auth.logout();
        router.navigate(['/login'], { queryParams: { sesionExpirada: '1' } });
      }
      return throwError(() => err);
    }),
  );
};
