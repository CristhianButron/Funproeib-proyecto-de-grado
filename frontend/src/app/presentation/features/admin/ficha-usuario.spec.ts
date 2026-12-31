import { of, throwError } from 'rxjs';
import { FichaUsuarioComponent } from './ficha-usuario';
import { LecturaCarnet } from '../../../domain/models/usuario.model';

const LISTA: LecturaCarnet = {
  habilitado: true, estado: 'LISTA',
  ci: { declarado: '1234567', leido: '1234567', resultado: 'COINCIDE' },
  nombres: { declarado: 'ANA', leido: 'ANITA', resultado: 'NO_COINCIDE' },
  apellidos: { declarado: 'QUISPE', resultado: 'NO_LEGIBLE' },
};

describe('FichaUsuarioComponent: lectura automática del carnet', () => {
  let servicio: any;
  let component: FichaUsuarioComponent;

  beforeEach(() => {
    vi.useFakeTimers();
    vi.stubGlobal('URL', { createObjectURL: () => 'blob:x' });
    const usuario = { id: 5, nombreCompleto: 'Ana Quispe' };
    servicio = {
      obtenerPorId: vi.fn(() => of(usuario)),
      obtenerCarnet: vi.fn(() => of(new Blob())),
      obtenerLecturaCarnet: vi.fn(() => of(LISTA)),
      volverALeerCarnet: vi.fn(() => of({ habilitado: true, estado: 'PENDIENTE' })),
      verificarIdentidad: vi.fn(() => of({ ...usuario, identidadVerificada: true })),
    };
    component = new FichaUsuarioComponent(
      { snapshot: { paramMap: { get: () => '5' } } } as any, {} as any, {} as any, servicio, {} as any,
      { mensaje: () => null, esError: () => false, notificar: vi.fn() } as any,
    );
  });

  afterEach(() => {
    component.ngOnDestroy();
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('muestra coincide, no coincide o no legible en cada dato', () => {
    component.ngOnInit();
    expect(component.filas(component.lectura()!).map(f => f.resultado.texto)).toEqual(['Coincide', 'No coincide', 'No legible']);
  });

  it('mientras está pendiente vuelve a consultar, y deja de hacerlo al terminar', () => {
    servicio.obtenerLecturaCarnet.mockReturnValueOnce(of({ habilitado: true, estado: 'PENDIENTE' }));
    component.ngOnInit();
    vi.advanceTimersByTime(20000);
    expect(component.lectura()?.estado).toBe('LISTA');
    expect(servicio.obtenerLecturaCarnet).toHaveBeenCalledTimes(2);
  });

  it('si la cuenta se habilitó sola lo dice al terminar la lectura, y una persona la puede confirmar', () => {
    servicio.obtenerLecturaCarnet.mockReturnValueOnce(of({ habilitado: true, estado: 'PENDIENTE' }));
    component.ngOnInit();
    servicio.obtenerPorId.mockReturnValue(of({ id: 5, nombreCompleto: 'Ana Quispe', identidadVerificada: true, verificadaAutomaticamente: true }));
    vi.advanceTimersByTime(5000);
    expect(component.usuario()?.verificadaAutomaticamente).toBe(true);
    component.verificarIdentidad();
    expect(component.usuario()?.verificadaAutomaticamente).toBeUndefined();
  });

  it('al salir de la pantalla deja de consultar', () => {
    servicio.obtenerLecturaCarnet.mockReturnValue(of({ habilitado: true, estado: 'PENDIENTE' }));
    component.ngOnInit();
    component.ngOnDestroy();
    vi.advanceTimersByTime(20000);
    expect(servicio.obtenerLecturaCarnet).toHaveBeenCalledTimes(1);
  });

  it('envía cuánto tardó la revisión y si la lectura estaba a la vista', () => {
    component.ngOnInit();
    vi.advanceTimersByTime(42000);
    component.verificarIdentidad();
    expect(servicio.verificarIdentidad).toHaveBeenCalledWith(5, { segundos: 42, conOcr: true });
  });

  it('avisa si el carnet está vencido o si las caras tienen números distintos', () => {
    component.ngOnInit();
    expect(component.avisos(LISTA)).toEqual([]);
    const avisos = component.avisos({ ...LISTA, vencido: true, ciReverso: '7654321' });
    expect(avisos[0]).toContain('vencido');
    expect(avisos[1]).toContain('1234567 y el reverso, 7654321');
  });

  it('pide una corrección con el motivo sugerido y conserva la cuenta', () => {
    servicio.obtenerLecturaCarnet.mockReturnValue(of({ ...LISTA, vencido: true }));
    servicio.pedirCorreccionCarnet = vi.fn((id: number, motivo: string) => of({ id, nombreCompleto: 'Ana Quispe', motivoCorreccion: motivo }));
    component.ngOnInit();
    component.abrirCorreccion();
    expect(component.motivo).toContain('Tu carnet está vencido');
    component.motivo = '  Foto borrosa ';
    vi.advanceTimersByTime(30000);
    component.pedirCorreccion();
    expect(servicio.pedirCorreccionCarnet).toHaveBeenCalledWith(5, 'Foto borrosa', { segundos: 30, conOcr: true });
    expect([component.usuario()?.motivoCorreccion, component.pidiendo()]).toEqual(['Foto borrosa', false]);
  });

  it('no pide una corrección sin motivo', () => {
    servicio.pedirCorreccionCarnet = vi.fn();
    component.ngOnInit();
    component.abrirCorreccion();
    component.pedirCorreccion();
    expect(servicio.pedirCorreccionCarnet).not.toHaveBeenCalled();
  });

  it('si la lectura falla, la identidad se puede verificar igual', () => {
    servicio.obtenerLecturaCarnet.mockReturnValue(throwError(() => new Error('falló')));
    component.ngOnInit();
    vi.advanceTimersByTime(10000);
    component.verificarIdentidad();
    expect(servicio.verificarIdentidad).toHaveBeenCalledWith(5, { segundos: 10, conOcr: false });
    expect(component.usuario()?.identidadVerificada).toBe(true);
  });
});
