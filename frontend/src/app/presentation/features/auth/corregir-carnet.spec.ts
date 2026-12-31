import { of, throwError } from 'rxjs';
import { CorregirCarnetComponent } from './corregir-carnet';

describe('CorregirCarnetComponent', () => {
  let servicio: any;
  const crear = (token: string | null) => {
    const c = new CorregirCarnetComponent({ snapshot: { queryParamMap: { get: () => token } } } as any, servicio);
    c.ngOnInit();
    return c;
  };

  beforeEach(() => {
    servicio = {
      obtenerCorreccionCarnet: vi.fn(() => of({ motivo: 'Foto borrosa', vence: '2026-05-10T10:00:00' })),
      corregirCarnet: vi.fn(() => of(undefined)),
    };
  });

  it('muestra el motivo y envía las dos fotos con el token', () => {
    const c = crear('abc');
    expect([c.estado(), c.correccion()?.motivo]).toEqual(['formulario', 'Foto borrosa']);
    const [anverso, reverso] = [new File(['1'], 'a.jpg'), new File(['2'], 'r.jpg')];
    c.carnetAnverso.set(anverso);
    c.enviar();
    expect(servicio.corregirCarnet).not.toHaveBeenCalled();
    c.carnetReverso.set(reverso);
    c.enviar();
    expect(servicio.corregirCarnet).toHaveBeenCalledWith('abc', anverso, reverso);
    expect(c.estado()).toBe('exito');
  });

  it('sin token o con un enlace vencido explica por qué no se puede usar', () => {
    expect(crear(null).estado()).toBe('noValido');
    expect(servicio.obtenerCorreccionCarnet).not.toHaveBeenCalled();
    servicio.obtenerCorreccionCarnet.mockReturnValue(throwError(() => ({ mensaje: 'Este enlace venció.' })));
    const c = crear('viejo');
    expect([c.estado(), c.error()]).toEqual(['noValido', 'Este enlace venció.']);
  });

  it('si el envío falla se puede volver a intentar', () => {
    servicio.corregirCarnet.mockReturnValue(throwError(() => ({ mensaje: 'No es una imagen' })));
    const c = crear('abc');
    c.carnetAnverso.set(new File(['1'], 'a.jpg'));
    c.carnetReverso.set(new File(['2'], 'r.jpg'));
    c.enviar();
    expect([c.estado(), c.error(), c.enviando()]).toEqual(['formulario', 'No es una imagen', false]);
  });
});
