import { of, throwError } from 'rxjs';
import { AdminDashboardComponent } from './dashboard';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';

function usuarioFake(overrides: Partial<UsuarioResponse> = {}): UsuarioResponse {
  return {
    id: 1, nombre: 'Ana', apellidoPaterno: 'Quispe', nombreCompleto: 'Ana Quispe',
    correo: 'ana@correo.com', ci: '1234567', rol: 'POSTULANTE',
    fechaRegistro: '2026-01-01', activo: true, emailVerificado: true, identidadVerificada: false,
    genero: 'FEMENINO', fechaNacimiento: '1990-01-01', edad: 36,
    nivelEducativo: 'LICENCIATURA',
    ...overrides,
  };
}

function programaFake(overrides: Partial<ProgramaResponse> = {}): ProgramaResponse {
  return {
    id: 1, nombre: 'Diplomado EIB', tipo: 'DIPLOMADO', fechaInicio: '2026-01-01',
    fechaFin: '2026-06-01', cuposDisponibles: 20, estado: 'ABIERTO',
    modulos: [], totalPostulantes: 0, totalBeneficiarios: 0,
    ...overrides,
  };
}

describe('AdminDashboardComponent', () => {
  let component: AdminDashboardComponent;
  let programaServiceFake: any;
  let usuarioServiceFake: any;
  let postulacionServiceFake: any;

  beforeEach(() => {
    programaServiceFake = { listarTodos: vi.fn(() => of([programaFake()])) };
    usuarioServiceFake = {
      listarPendientesIdentidad: vi.fn(() => of([usuarioFake({ id: 5, identidadVerificada: false })])),
    };
    postulacionServiceFake = { listarPorEstado: vi.fn(() => of([])) };
    component = new AdminDashboardComponent(programaServiceFake, usuarioServiceFake, postulacionServiceFake,
      { listarTodos: () => of([{ activo: true }]) } as any, { resumen: () => of({ FALLIDO: 0 }) } as any,
      { buscar: () => of({ totalElementos: 3 }) } as any);
  });

  it('carga las cuentas pendientes de verificación de identidad al iniciar', () => {
    component.ngOnInit();

    expect(usuarioServiceFake.listarPendientesIdentidad).toHaveBeenCalled();
    expect(component.pendientesIdentidad().map(u => u.id)).toEqual([5]);
  });

  it('si no hay cuentas pendientes, la lista queda vacía', () => {
    usuarioServiceFake.listarPendientesIdentidad.mockReturnValue(of([]));

    component.ngOnInit();

    expect(component.pendientesIdentidad()).toEqual([]);
  });

  it('un error al cargar pendientes de identidad no rompe el resto del dashboard', () => {
    usuarioServiceFake.listarPendientesIdentidad.mockReturnValue(
      new (class { subscribe(o: any) { o.error(new Error('falló')); } })() as any
    );

    expect(() => component.ngOnInit()).not.toThrow();
    expect(component.pendientesIdentidad()).toEqual([]);
  });

  it('cuenta los programas por etapa', () => {
    component.ngOnInit();
    expect(component.kpis().map(k => [k.label, k.valor])).toEqual([['en borrador', 0], ['abiertos', 1], ['activos', 0], ['cerrados', 0]]);
    expect(component.cargando()).toBe(false);
  });

  it('reúne lo pendiente, con las personas que esperan antes que los borradores', () => {
    programaServiceFake.listarTodos.mockReturnValue(of([programaFake({ id: 3, estado: 'BORRADOR' })]));
    postulacionServiceFake.listarPorEstado.mockImplementation((e: string) => of(e === 'PENDIENTE' ? [{}, {}] : [{}]));
    component.ngOnInit();
    expect(component.tareas().map(t => t.titulo)).toEqual([
      '1 cuenta por verificar', '3 documentos por revisar', '2 postulaciones por evaluar', '1 postulación por decidir', 'Terminar de configurar «Diplomado EIB»',
    ]);
    expect(component.tareas()[4]).toMatchObject({ ruta: ['/admin/programas', 3], parametros: { paso: 'revision' } });
  });

  it('si algo falla no afirma que no haya pendientes', () => {
    postulacionServiceFake.listarPorEstado.mockReturnValue(throwError(() => new Error('falló')));
    component.ngOnInit();
    expect(component.incompleto()).toBe(true);
  });
});
