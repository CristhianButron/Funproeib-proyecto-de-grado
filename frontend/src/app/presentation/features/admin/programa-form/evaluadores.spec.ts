import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ProgramaEvaluadoresComponent } from './evaluadores';
import { ProgramaService } from '../../../../application/services/programa.service';
import { UsuarioService } from '../../../../application/services/usuario.service';
import { ToastService } from '../../../shared/services/toast.service';
import { UsuarioResponse } from '../../../../domain/models/usuario.model';

function evaluador(id: number, nombreCompleto: string): UsuarioResponse {
  return {
    id, nombre: nombreCompleto.split(' ')[0], apellidoPaterno: nombreCompleto.split(' ')[1] ?? '', nombreCompleto,
    correo: `${nombreCompleto.toLowerCase().replace(/\s+/g, '.')}@correo.com`, ci: String(1000 + id), rol: 'EVALUADOR',
    fechaRegistro: '2026-01-01', activo: true, genero: 'FEMENINO', fechaNacimiento: '1990-01-01', edad: 36,
    nivelEducativo: 'LICENCIATURA',
  };
}

describe('ProgramaEvaluadores - Evaluadores asignados', () => {
  let component: ProgramaEvaluadoresComponent;
  let toast: ToastService;
  let programaServiceFake: any;
  let usuarioServiceFake: any;

  beforeEach(() => {
    programaServiceFake = {
      evaluadoresAsignados: vi.fn(() => of([evaluador(2, 'Beto Mamani')])),
      actualizarEvaluadoresAsignados: vi.fn(),
    };
    usuarioServiceFake = {
      listarTodos: vi.fn(() => of([evaluador(2, 'Beto Mamani'), evaluador(5, 'Clara Soliz')])),
    };
    toast = new ToastService();
    TestBed.configureTestingModule({
      providers: [
        { provide: ProgramaService, useValue: programaServiceFake },
        { provide: UsuarioService, useValue: usuarioServiceFake },
        { provide: ToastService, useValue: toast },
      ],
    });
    const fixture = TestBed.createComponent(ProgramaEvaluadoresComponent);
    fixture.componentRef.setInput('idPrograma', 9);
    component = fixture.componentInstance;
    fixture.detectChanges();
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
    programaServiceFake.actualizarEvaluadoresAsignados.mockReturnValue(throwError(() => ({ mensaje: 'Hay un usuario que no existe o no tiene rol EVALUADOR' })));

    component.alternarEvaluador(5);

    expect(toast.mensaje()).toBe('Hay un usuario que no existe o no tiene rol EVALUADOR');
    expect(component.evaluadoresAsignados()).toEqual([2]);
    expect(component.guardandoEvaluadores()).toBe(false);
  });
});
