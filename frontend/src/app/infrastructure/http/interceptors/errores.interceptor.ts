import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { ErrorApi } from '../../../domain/models/error-api';

/** Único lugar que conoce la forma de un error HTTP. Debe ir primero en la lista: los demás interceptores ven el error original. */
export const erroresInterceptor: HttpInterceptorFn = (req, next) =>
  next(req).pipe(
    catchError((err: unknown) => {
      if (!(err instanceof HttpErrorResponse)) return throwError(() => err);
      const mensaje = err.error?.mensaje;
      return throwError(() => new ErrorApi(typeof mensaje === 'string' && mensaje ? mensaje : null, err.status));
    }),
  );
