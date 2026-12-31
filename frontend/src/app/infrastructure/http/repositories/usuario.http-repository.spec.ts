import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { UsuarioService } from '../../../application/services/usuario.service';
import { provideInfraestructura } from '../../providers';

describe('UsuarioService (llamadas HTTP)', () => {
  let service: UsuarioService;
  let httpMock: HttpTestingController;
  const base = 'http://localhost:8080/api';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideInfraestructura()],
    });
    service = TestBed.inject(UsuarioService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('registrar hace POST a /usuarios/registro con un FormData que incluye los datos y las dos fotos del carnet', () => {
    const body = { correo: 'a@b.com' } as any;
    const anverso = new File(['a'], 'anverso.jpg', { type: 'image/jpeg' });
    const reverso = new File(['r'], 'reverso.jpg', { type: 'image/jpeg' });
    service.registrar(body, anverso, reverso).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/registro`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toBeInstanceOf(FormData);
    const formData = req.request.body as FormData;
    expect(formData.get('carnetAnverso')).toBe(anverso);
    expect(formData.get('carnetReverso')).toBe(reverso);
    expect(formData.get('datos')).toBeInstanceOf(Blob);
    req.flush({});
  });

  it('login hace POST a /usuarios/login', () => {
    service.login({ correo: 'a@b.com', contrasena: '123' }).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/login`);
    expect(req.request.method).toBe('POST');
    req.flush({});
  });

  it('obtenerPorId hace GET a /usuarios/{id}', () => {
    service.obtenerPorId(5).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/5`);
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('listarTodos hace GET a /usuarios', () => {
    service.listarTodos().subscribe();
    const req = httpMock.expectOne(`${base}/usuarios`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('verificarCorreo hace GET con el token en la query string', () => {
    service.verificarCorreo('abc-123').subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/verificar-correo?token=abc-123`);
    expect(req.request.method).toBe('GET');
    req.flush(null);
  });

  it('reenviarVerificacion hace POST a /usuarios/reenviar-verificacion', () => {
    service.reenviarVerificacion({ correo: 'a@b.com' }).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/reenviar-verificacion`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ correo: 'a@b.com' });
    req.flush(null);
  });

  it('cambiarPassword hace POST a /usuarios/cambiar-password', () => {
    const body = { idUsuario: 1, contrasenaActual: 'a', contrasenaNueva: 'b' };
    service.cambiarPassword(body).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/cambiar-password`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(body);
    req.flush(null);
  });

  it('cambiarRol hace PATCH a /usuarios/{id}/rol con el rol en la query string', () => {
    service.cambiarRol(7, 'EVALUADOR').subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/7/rol?rol=EVALUADOR`);
    expect(req.request.method).toBe('PATCH');
    req.flush({});
  });

  it('cambiarActivo hace PATCH a /usuarios/{id}/activo con el valor en la query string', () => {
    service.cambiarActivo(7, false).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/7/activo?activo=false`);
    expect(req.request.method).toBe('PATCH');
    req.flush({});
  });

  it('verificarIdentidad hace PATCH a /usuarios/{id}/identidad/verificar', () => {
    service.verificarIdentidad(7, { segundos: 40, conOcr: true }).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/7/identidad/verificar?segundos=40&conOcr=true`);
    expect(req.request.method).toBe('PATCH');
    req.flush({});
  });

  it('rechazarIdentidad hace PATCH a /usuarios/{id}/identidad/rechazar', () => {
    service.rechazarIdentidad(7, { segundos: 40, conOcr: true }).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/7/identidad/rechazar?segundos=40&conOcr=true`);
    expect(req.request.method).toBe('PATCH');
    req.flush(null);
  });

  it('pedirCorreccionCarnet envía el motivo y la medición en el cuerpo', () => {
    service.pedirCorreccionCarnet(7, 'Foto borrosa', { segundos: 40, conOcr: true }).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/7/identidad/correccion`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ motivo: 'Foto borrosa', segundos: 40, conOcr: true });
    req.flush({});
  });

  it('corregirCarnet sube las dos fotos con el token del enlace', () => {
    service.corregirCarnet('abc', new File(['1'], 'a.jpg'), new File(['2'], 'r.jpg')).subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/corregir-carnet`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.get('token')).toBe('abc');
    expect([req.request.body.get('carnetAnverso').name, req.request.body.get('carnetReverso').name]).toEqual(['a.jpg', 'r.jpg']);
    req.flush(null);
  });

  it('obtenerCarnet hace GET a /usuarios/{id}/carnet/{lado} pidiendo un blob', () => {
    service.obtenerCarnet(7, 'anverso').subscribe();
    const req = httpMock.expectOne(`${base}/usuarios/7/carnet/anverso`);
    expect(req.request.method).toBe('GET');
    expect(req.request.responseType).toBe('blob');
    req.flush(new Blob());
  });
});
