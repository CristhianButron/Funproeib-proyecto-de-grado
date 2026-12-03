import { of, throwError } from 'rxjs';
import { ProgramaFormComponent } from './programa-form';
import { ToastService } from '../../core/services/toast.service';
import { CriterioEvaluacionResponse } from '../../core/models/evaluacion.model';
import { ReqDocumentoResponse } from '../../core/models/documento.model';
import { ProgramaResponse } from '../../core/models/programa.model';
import { UsuarioResponse } from '../../core/models/usuario.model';

function criterio(id: number, orden: number, nombreCriterio: string, activo = true): CriterioEvaluacionResponse {
  return { id, orden, nombreCriterio, descripcion: '', activo };
}

function requisito(id: number, nombreDocumento: string): ReqDocumentoResponse {
  return { id, idPrograma: 9, nombrePrograma: 'Diplomado EIB', nombreDocumento, descripcion: '', obligatorio: true, tipoPermitido: 'PDF' };
}

function evaluador(id: number, nombreCompleto: string): UsuarioResponse {
  return {
    id, nombre: nombreCompleto.split(' ')[0], apellidoPaterno: nombreCompleto.split(' ')[1] ?? '', nombreCompleto,
    correo: `${nombreCompleto.toLowerCase().replace(/\s+/g, '.')}@correo.com`, ci: String(1000 + id), rol: 'EVALUADOR',
    fechaRegistro: '2026-01-01', activo: true, genero: 'FEMENINO', fechaNacimiento: '1990-01-01', edad: 36,
    nivelEducativo: 'LICENCIATURA',
  };
}

function programaDePrueba(): ProgramaResponse {
  return {
    id: 9, nombre: 'Diplomado EIB', tipo: 'DIPLOMADO', fechaInicio: '2026-01-01', fechaFin: '2026-06-01',
    cuposDisponibles: 30, estado: 'BORRADOR', modulos: [], totalPostulantes: 0, totalBeneficiarios: 0,
  };
}

describe('ProgramaFormComponent - CRUD de criterios de evaluación', () => {
  let component: ProgramaFormComponent;
  let criterioServiceFake: any;
  let reqDocServiceFake: any;
  const routeFake = { snapshot: { paramMap: { get: () => null } } };
  const routerFake = { navigate: vi.fn() };
  const programaServiceFake = {};
  const preguntaServiceFake = {};
  const usuarioServiceFake = {};
  const authFake = { esAdmin: () => true };
  const confirmDialogFake = { confirmar: vi.fn() };

  function seisCriterios(): CriterioEvaluacionResponse[] {
    return [1, 2, 3, 4, 5, 6].map(i => criterio(i, i, `Criterio ${i}`));
  }

  beforeEach(() => {
    criterioServiceFake = {
      listarTodos: vi.fn(() => of(seisCriterios())),
      crear: vi.fn(),
      actualizar: vi.fn(),
      cambiarActivo: vi.fn(),
      eliminar: vi.fn(),
    };
    reqDocServiceFake = {
      listarPorPrograma: vi.fn(() => of([])),
      crear: vi.fn(),
      actualizar: vi.fn(),
      eliminar: vi.fn(),
    };
    component = new ProgramaFormComponent(
      routeFake as any, routerFake as any,
      programaServiceFake as any, criterioServiceFake, reqDocServiceFake, preguntaServiceFake as any, usuarioServiceFake as any, authFake as any,
      confirmDialogFake as any, new ToastService(),
    );
    component.ngOnInit();
  });

  it('calcula el valor por criterio como 100/activos', () => {
    expect(component.valorPorCriterio()).toBe('16.67');
  });

  it('con 5 criterios activos (uno inactivo) el valor por criterio es 20.00', () => {
    const datos = seisCriterios();
    datos[5].activo = false;
    criterioServiceFake.listarTodos.mockReturnValue(of(datos));
    component.ngOnInit();
    expect(component.valorPorCriterio()).toBe('20.00');
  });

  it('agregarCriterio rechaza un nombre vacío sin llamar al servicio', () => {
    component.nuevoCriterio = { nombreCriterio: '   ', descripcion: '' };
    component.agregarCriterio();
    expect(criterioServiceFake.crear).not.toHaveBeenCalled();
    expect(component.nombreCriterioInvalido()).toBe(true);
  });

  it('agregarCriterio exitoso agrega el criterio a la lista y recorta espacios', () => {
    const nuevo = criterio(7, 7, 'Puntualidad');
    criterioServiceFake.crear.mockReturnValue(of(nuevo));
    component.nuevoCriterio = { nombreCriterio: '  Puntualidad  ', descripcion: '' };
    component.agregarCriterio();
    expect(criterioServiceFake.crear).toHaveBeenCalledWith({ nombreCriterio: 'Puntualidad', descripcion: undefined });
    expect(component.criterios()).toHaveLength(7);
    expect(component.nuevoCriterio.nombreCriterio).toBe('');
  });

  it('agregarCriterio con error del backend lo muestra', () => {
    criterioServiceFake.crear.mockReturnValue(throwError(() => ({ error: { mensaje: 'Ya existe un criterio con ese nombre' } })));
    component.nuevoCriterio = { nombreCriterio: 'Repetido', descripcion: '' };
    component.agregarCriterio();
    expect(component.mensaje()).toBe('Ya existe un criterio con ese nombre');
    expect(component.mensajeError()).toBe(true);
  });

  it('iniciarEdicionCriterio precarga el formulario y cancelarEdicionCriterio lo cierra', () => {
    const c = component.criterios()[0];
    component.iniciarEdicionCriterio(c);
    expect(component.editandoCriterioId()).toBe(c.id);
    expect(component.edicionCriterio.nombreCriterio).toBe(c.nombreCriterio);
    component.cancelarEdicionCriterio();
    expect(component.editandoCriterioId()).toBeNull();
  });

  it('guardarEdicionCriterio actualiza el criterio en la lista', () => {
    const c = component.criterios()[0];
    const actualizado = { ...c, nombreCriterio: 'Nuevo nombre' };
    criterioServiceFake.actualizar.mockReturnValue(of(actualizado));
    component.iniciarEdicionCriterio(c);
    component.edicionCriterio.nombreCriterio = 'Nuevo nombre';
    component.guardarEdicionCriterio(c);
    expect(component.criterios().find(x => x.id === c.id)?.nombreCriterio).toBe('Nuevo nombre');
    expect(component.editandoCriterioId()).toBeNull();
  });

  it('desactivarCriterio actualiza el estado activo del criterio en la lista', () => {
    const c = component.criterios()[0];
    const desactivado = { ...c, activo: false };
    criterioServiceFake.cambiarActivo.mockReturnValue(of(desactivado));
    component.desactivarCriterio(c);
    expect(criterioServiceFake.cambiarActivo).toHaveBeenCalledWith(c.id, false);
    expect(component.criterios().find(x => x.id === c.id)?.activo).toBe(false);
  });

  it('desactivarCriterio el último activo muestra el error del backend sin modificar la lista', () => {
    const c = component.criterios()[0];
    criterioServiceFake.cambiarActivo.mockReturnValue(throwError(() => ({ error: { mensaje: 'Debe haber al menos un criterio de evaluación activo' } })));
    component.desactivarCriterio(c);
    expect(component.mensaje()).toBe('Debe haber al menos un criterio de evaluación activo');
    expect(component.criterios().find(x => x.id === c.id)?.activo).toBe(true);
  });

  it('activarCriterio reactiva un criterio inactivo', () => {
    const datos = seisCriterios();
    datos[5].activo = false;
    criterioServiceFake.listarTodos.mockReturnValue(of(datos));
    component.ngOnInit();
    const reactivado = { ...datos[5], activo: true };
    criterioServiceFake.cambiarActivo.mockReturnValue(of(reactivado));
    component.activarCriterio(datos[5]);
    expect(criterioServiceFake.cambiarActivo).toHaveBeenCalledWith(datos[5].id, true);
    expect(component.criterios().find(x => x.id === datos[5].id)?.activo).toBe(true);
  });

  it('eliminarCriterio borra el criterio de la lista si se confirma', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(true);
    criterioServiceFake.eliminar.mockReturnValue(of(undefined));
    const c = component.criterios()[0];

    await component.eliminarCriterio(c);

    expect(criterioServiceFake.eliminar).toHaveBeenCalledWith(c.id);
    expect(component.criterios().find(x => x.id === c.id)).toBeUndefined();
  });

  it('eliminarCriterio no hace nada si no se confirma', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(false);
    const c = component.criterios()[0];

    await component.eliminarCriterio(c);

    expect(criterioServiceFake.eliminar).not.toHaveBeenCalled();
  });

  it('eliminarCriterio muestra el error del backend sin modificar la lista si ya se usó', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(true);
    criterioServiceFake.eliminar.mockReturnValue(throwError(() => ({ error: { mensaje: 'No se puede eliminar: ya se usó en evaluaciones registradas. Desactívalo en su lugar.' } })));
    const c = component.criterios()[0];

    await component.eliminarCriterio(c);

    expect(component.mensaje()).toBe('No se puede eliminar: ya se usó en evaluaciones registradas. Desactívalo en su lugar.');
    expect(component.criterios().find(x => x.id === c.id)).toBeDefined();
  });
});

describe('ProgramaFormComponent - CRUD de requisitos de documentos', () => {
  let component: ProgramaFormComponent;
  let reqDocServiceFake: any;
  const routeFake = { snapshot: { paramMap: { get: () => null } } };
  const routerFake = { navigate: vi.fn() };
  const programaServiceFake = {};
  const criterioServiceFake = { listarTodos: vi.fn(() => of([])) };
  const preguntaServiceFake = {};
  const usuarioServiceFake = {};
  const authFake = { esAdmin: () => true };
  const confirmDialogFake = { confirmar: vi.fn() };

  beforeEach(() => {
    reqDocServiceFake = {
      listarPorPrograma: vi.fn(() => of([])),
      crear: vi.fn(),
      actualizar: vi.fn(),
      eliminar: vi.fn(),
    };
    component = new ProgramaFormComponent(
      routeFake as any, routerFake as any,
      programaServiceFake as any, criterioServiceFake as any, reqDocServiceFake, preguntaServiceFake as any, usuarioServiceFake as any, authFake as any,
      confirmDialogFake as any, new ToastService(),
    );
    component.ngOnInit();
    component.requisitos.set([requisito(1, 'Hoja de vida'), requisito(2, 'Carta de motivación')]);
  });

  it('iniciarEdicionReq precarga el formulario y cancelarEdicionReq lo cierra', () => {
    const r = component.requisitos()[0];
    component.iniciarEdicionReq(r);
    expect(component.editandoReqId()).toBe(r.id);
    expect(component.edicionReq.nombreDocumento).toBe(r.nombreDocumento);
    component.cancelarEdicionReq();
    expect(component.editandoReqId()).toBeNull();
  });

  it('guardarEdicionReq actualiza el requisito en la lista', () => {
    const r = component.requisitos()[0];
    const actualizado = { ...r, nombreDocumento: 'Cédula de identidad' };
    reqDocServiceFake.actualizar.mockReturnValue(of(actualizado));
    component.iniciarEdicionReq(r);
    component.edicionReq.nombreDocumento = 'Cédula de identidad';
    component.guardarEdicionReq(r);
    expect(reqDocServiceFake.actualizar).toHaveBeenCalledWith(r.id, { idPrograma: r.idPrograma, ...component.edicionReq });
    expect(component.requisitos().find(x => x.id === r.id)?.nombreDocumento).toBe('Cédula de identidad');
    expect(component.editandoReqId()).toBeNull();
  });

  it('eliminarReq quita el requisito de la lista si se confirma', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(true);
    reqDocServiceFake.eliminar.mockReturnValue(of(undefined));
    const r = component.requisitos()[0];

    await component.eliminarReq(r);

    expect(reqDocServiceFake.eliminar).toHaveBeenCalledWith(r.id);
    expect(component.requisitos().find(x => x.id === r.id)).toBeUndefined();
  });

  it('eliminarReq no hace nada si no se confirma', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(false);
    const r = component.requisitos()[0];

    await component.eliminarReq(r);

    expect(reqDocServiceFake.eliminar).not.toHaveBeenCalled();
  });

  it('eliminarReq muestra el error del backend sin modificar la lista si ya tiene documentos subidos', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(true);
    reqDocServiceFake.eliminar.mockReturnValue(throwError(() => ({ error: { mensaje: 'No se puede eliminar: ya hay postulantes que subieron este documento. Puedes editarlo en su lugar.' } })));
    const r = component.requisitos()[0];

    await component.eliminarReq(r);

    expect(component.mensaje()).toBe('No se puede eliminar: ya hay postulantes que subieron este documento. Puedes editarlo en su lugar.');
    expect(component.requisitos().find(x => x.id === r.id)).toBeDefined();
  });
});

describe('ProgramaFormComponent - Evaluadores asignados', () => {
  let component: ProgramaFormComponent;
  let programaServiceFake: any;
  let usuarioServiceFake: any;
  const routeFake = { snapshot: { paramMap: { get: () => '9' }, queryParamMap: { get: () => null } } };
  const routerFake = { navigate: vi.fn() };
  const criterioServiceFake = { listarTodos: vi.fn(() => of([])) };
  const reqDocServiceFake = { listarPorPrograma: vi.fn(() => of([])) };
  const preguntaServiceFake = { listarPorPrograma: vi.fn(() => of([])) };
  const authAdminFake = { esAdmin: () => true };
  const confirmDialogFake = { confirmar: vi.fn() };

  beforeEach(() => {
    programaServiceFake = {
      obtenerPorId: vi.fn(() => of(programaDePrueba())),
      evaluadoresAsignados: vi.fn(() => of([evaluador(2, 'Beto Mamani')])),
      actualizarEvaluadoresAsignados: vi.fn(),
    };
    usuarioServiceFake = {
      listarTodos: vi.fn(() => of([evaluador(2, 'Beto Mamani'), evaluador(5, 'Clara Soliz')])),
    };
    component = new ProgramaFormComponent(
      routeFake as any, routerFake as any,
      programaServiceFake, criterioServiceFake as any, reqDocServiceFake as any, preguntaServiceFake as any, usuarioServiceFake, authAdminFake as any,
      confirmDialogFake as any, new ToastService(),
    );
    component.ngOnInit();
  });

  it('un evaluador (no admin) no ve la sección de Evaluadores asignados en el menú', () => {
    const authEvaluadorFake = { esAdmin: () => false };
    const otro = new ProgramaFormComponent(
      routeFake as any, routerFake as any,
      programaServiceFake, criterioServiceFake as any, reqDocServiceFake as any, preguntaServiceFake as any, usuarioServiceFake, authEvaluadorFake as any,
      confirmDialogFake as any, new ToastService(),
    );
    otro.ngOnInit();

    expect(otro.secciones.some(s => s.id === 'evaluadores')).toBe(false);
    expect(otro.secciones.length).toBe(component.secciones.length - 1);
  });

  it('irASeccion no deja entrar a "evaluadores" si no es admin, aunque se llame directo', () => {
    const authEvaluadorFake = { esAdmin: () => false };
    const otro = new ProgramaFormComponent(
      routeFake as any, routerFake as any,
      programaServiceFake, criterioServiceFake as any, reqDocServiceFake as any, preguntaServiceFake as any, usuarioServiceFake, authEvaluadorFake as any,
      confirmDialogFake as any, new ToastService(),
    );
    otro.ngOnInit();

    otro.irASeccion('evaluadores');

    expect(otro.seccionActiva()).not.toBe('evaluadores');
  });

  it('carga la lista de evaluadores y cuáles están asignados al programa', () => {
    expect(component.evaluadores().map(e => e.id)).toEqual([2, 5]);
    expect(component.evaluadoresAsignados()).toEqual([2]);
    expect(component.tieneEvaluadorAsignado(2)).toBe(true);
    expect(component.tieneEvaluadorAsignado(5)).toBe(false);
  });

  it('alternarEvaluador agrega un evaluador no asignado y manda la lista completa', () => {
    programaServiceFake.actualizarEvaluadoresAsignados.mockReturnValue(of(undefined));

    component.alternarEvaluador(5);

    expect(programaServiceFake.actualizarEvaluadoresAsignados).toHaveBeenCalledWith(9, [2, 5]);
    expect(component.evaluadoresAsignados()).toEqual([2, 5]);
    expect(component.guardandoEvaluadores()).toBe(false);
  });

  it('alternarEvaluador quita a un evaluador ya asignado', () => {
    programaServiceFake.actualizarEvaluadoresAsignados.mockReturnValue(of(undefined));

    component.alternarEvaluador(2);

    expect(programaServiceFake.actualizarEvaluadoresAsignados).toHaveBeenCalledWith(9, []);
    expect(component.evaluadoresAsignados()).toEqual([]);
  });

  it('alternarEvaluador muestra el error del backend y no modifica la lista local si falla', () => {
    programaServiceFake.actualizarEvaluadoresAsignados.mockReturnValue(throwError(() => ({ error: { mensaje: 'Hay un usuario que no existe o no tiene rol EVALUADOR' } })));

    component.alternarEvaluador(5);

    expect(component.mensaje()).toBe('Hay un usuario que no existe o no tiene rol EVALUADOR');
    expect(component.evaluadoresAsignados()).toEqual([2]);
    expect(component.guardandoEvaluadores()).toBe(false);
  });
});
