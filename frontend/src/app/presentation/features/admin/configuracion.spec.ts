import { of, throwError } from 'rxjs';
import { ConfiguracionComponent } from './configuracion';

describe('ConfiguracionComponent', () => {
  function crear(criterios: unknown[], usuarios: unknown[], programas: unknown[], correos: unknown = of({ ENVIADO: 0, SIMULADO: 2, PENDIENTE: 0, FALLIDO: 0 })) {
    const de = (x: unknown) => ({ listarTodos: () => of(x), resumen: () => x }) as any;
    const c = new ConfiguracionComponent(de(criterios), de(usuarios), de(programas), de(correos));
    c.ngOnInit();
    return c;
  }

  it('destaca un único próximo paso: el primero que falta', () => {
    const c = crear([{ activo: true }], [{ rol: 'POSTULANTE', activo: true }], []);
    expect(c.pasos().map(p => [p.listo, p.siguiente])).toEqual([[true, false], [false, true], [false, false]]);
  });

  it('con todo listo no destaca nada', () => {
    const c = crear([{ activo: true }], [{ rol: 'EVALUADOR', activo: true }], [{ estado: 'ABIERTO' }]);
    expect(c.pasos().every(p => p.listo && !p.siguiente)).toBe(true);
    expect(c.pasos()[2].situacion).toBe('1 programa, 1 recibe postulaciones.');
    expect(c.textoCorreos()).toContain('desactivado');
  });

  it('avisa si no pudo comprobar algo', () => {
    expect(crear([], [], [], throwError(() => new Error('sin conexión'))).error()).toBe(true);
  });
});
