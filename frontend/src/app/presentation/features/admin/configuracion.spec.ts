import { of, throwError } from 'rxjs';
import { ConfiguracionComponent } from './configuracion';

describe('ConfiguracionComponent', () => {
  function crear(cambios: Record<string, unknown> = {}) {
    const datos = { criterios: of([{ activo: true }, { activo: false }]), usuarios: of([{}, {}]), porVerificar: of([]), correos: of({ ENVIADO: 1, SIMULADO: 0, FALLIDO: 0 }), bloqueados: of([]), ...cambios };
    const c = new ConfiguracionComponent({ listarTodos: () => datos.criterios } as any,
      { listarTodos: () => datos.usuarios, listarPendientesIdentidad: () => datos.porVerificar } as any,
      { resumen: () => datos.correos } as any, { listarActivos: () => datos.bloqueados } as any);
    c.ngOnInit();
    return c;
  }

  it('resume cada apartado sin pedir atención si todo está bien', () => {
    expect(crear().apartados().map(a => [a.situacion, a.atencion])).toEqual([['1 activo', false], ['2 cuentas', false], ['1 enviado', false], ['Nadie', false]]);
  });

  it('señala lo que necesita atención', () => {
    const c = crear({ criterios: of([]), porVerificar: of([{}, {}, {}]), correos: of({ ENVIADO: 9, SIMULADO: 0, FALLIDO: 2 }) });
    expect(c.apartados().map(a => [a.situacion, a.atencion])).toEqual([['Falta definirlos', true], ['3 por verificar', true], ['2 fallidos', true], ['Nadie', false]]);
  });

  it('avisa si el envío está desactivado o si algo no se pudo cargar', () => {
    expect(crear({ correos: of({ ENVIADO: 0, SIMULADO: 4, FALLIDO: 0 }) }).apartados()[2].situacion).toContain('desactivado');
    expect(crear({ usuarios: throwError(() => new Error('falló')) }).error()).toBe(true);
  });
});
