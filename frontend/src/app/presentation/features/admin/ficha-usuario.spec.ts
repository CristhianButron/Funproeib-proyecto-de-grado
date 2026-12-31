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

  it('si la lectura falla, la identidad se puede verificar igual', () => {
    servicio.obtenerLecturaCarnet.mockReturnValue(throwError(() => new Error('falló')));
    component.ngOnInit();
    vi.advanceTimersByTime(10000);
    component.verificarIdentidad();
    expect(servicio.verificarIdentidad).toHaveBeenCalledWith(5, { segundos: 10, conOcr: false });
    expect(component.usuario()?.identidadVerificada).toBe(true);
  });
});
