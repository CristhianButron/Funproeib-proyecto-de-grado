import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';
import { provideInfraestructura } from './infrastructure/providers';
import { authInterceptor } from './infrastructure/http/interceptors/auth.interceptor';
import { sesionExpiradaInterceptor } from './infrastructure/http/interceptors/sesion-expirada.interceptor';
import { erroresInterceptor } from './infrastructure/http/interceptors/errores.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([erroresInterceptor, authInterceptor, sesionExpiradaInterceptor])),
    provideInfraestructura(),
  ],
};
