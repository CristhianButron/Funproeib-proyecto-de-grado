import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthService } from '../../../application/services/auth.service';
import { ErrorApi } from '../../../domain/models/error-api';
import { erroresInterceptor } from './errores.interceptor';
import { sesionExpiradaInterceptor } from './sesion-expirada.interceptor';

describe('erroresInterceptor', () => {
  const auth = { estaAutenticado: () => true, logout: vi.fn() };
  const router = { navigate: vi.fn() };
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([erroresInterceptor, sesionExpiradaInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  function pedir(): { error?: ErrorApi } {
    const resultado: { error?: ErrorApi } = {};
    TestBed.inject(HttpClient).get('/api/x').subscribe({ error: (e) => (resultado.error = e) });
    return resultado;
  }

  it('entrega el mensaje y el estado del backend', () => {
    const r = pedir();
    http.expectOne('/api/x').flush({ mensaje: 'Sin cupos' }, { status: 422, statusText: 'x' });
    expect(r.error).toBeInstanceOf(ErrorApi);
    expect(r.error).toMatchObject({ mensaje: 'Sin cupos', estado: 422 });
  });

  it('sin conexión no inventa un mensaje', () => {
    const r = pedir();
    http.expectOne('/api/x').error(new ProgressEvent('error'));
    expect(r.error).toMatchObject({ mensaje: null, estado: 0 });
  });

  it('un 401 con sesión abierta sigue cerrando la sesión', () => {
    pedir();
    http.expectOne('/api/x').flush(null, { status: 401, statusText: 'x' });
    expect(auth.logout).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { sesionExpirada: '1' } });
  });
});
