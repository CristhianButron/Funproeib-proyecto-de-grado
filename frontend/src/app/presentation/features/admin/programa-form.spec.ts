import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ProgramaFormComponent } from './programa-form';
import { ProgramaService } from '../../../application/services/programa.service';
import { ReqDocumentoService } from '../../../application/services/reqdoc.service';
import { AuthService } from '../../../application/services/auth.service';
import { ToastService } from '../../shared/services/toast.service';
import { ProgramaResponse } from '../../../domain/models/programa.model';

function programaDePrueba(): ProgramaResponse {
  return {
    id: 9, nombre: 'Diplomado EIB', tipo: 'DIPLOMADO', fechaInicio: '2026-01-01', fechaFin: '2026-06-01',
    cuposDisponibles: 30, estado: 'BORRADOR', modulos: [], totalPostulantes: 0, totalBeneficiarios: 0,
  };
}

describe('ProgramaFormComponent - pasos y datos del programa', () => {
  let programaService: any;

  function crear(id: string, esAdmin = true, paso: string | null = null) {
    programaService = {
      obtenerPorId: vi.fn(() => of(programaDePrueba())),
      crear: vi.fn(() => of(programaDePrueba())),
      actualizar: vi.fn(() => of(programaDePrueba())),
    };
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => id }, queryParamMap: { get: () => paso } } } },
        { provide: ProgramaService, useValue: programaService },
        { provide: ReqDocumentoService, useValue: { listarPorPrograma: () => of([]) } },
        { provide: AuthService, useValue: { esAdmin: () => esAdmin } },
        { provide: ToastService, useValue: new ToastService() },
      ],
    });
    const fixture = TestBed.createComponent(ProgramaFormComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('un evaluador no ve ni puede abrir "Evaluadores asignados"', () => {
    const component = crear('9', false, 'evaluadores').componentInstance;
    expect(component.secciones.some(s => s.id === 'evaluadores')).toBe(false);
    component.irASeccion('evaluadores');
    expect(component.seccionActiva()).toBe('datos');
  });

  it('un programa nuevo no deja abrir las secciones que necesitan que ya exista', () => {
    const component = crear('nuevo').componentInstance;
    component.irASeccion('requisitos');
    expect(component.seccionActiva()).toBe('datos');
  });

  it('después de guardar toma los id de los módulos nuevos, para no duplicarlos al guardar otra vez', () => {
    const component = crear('9').componentInstance;
    component.form.modulos = [{ nombre: 'Uno' }];
    programaService.actualizar.mockReturnValue(of({ ...programaDePrueba(), modulos: [{ id: 5, nombre: 'Uno' }] }));
    component.guardarDatos();
    expect(component.form.modulos).toEqual([{ id: 5, nombre: 'Uno' }]);
  });

  it('con datos inválidos no guarda y muestra qué falta, aunque se guarde desde otra sección', () => {
    const fixture = crear('nuevo');
    fixture.componentInstance.irASeccion('descripcion');
    fixture.componentInstance.continuar();
    fixture.detectChanges();
    expect(programaService.crear).not.toHaveBeenCalled();
    expect(fixture.nativeElement.textContent.match(/Campo requerido/g)).toHaveLength(3);
  });

  it('guarda y avanza hasta la sección de requisitos', () => {
    const fixture = crear('9');
    fixture.componentInstance.continuar();
    expect(programaService.actualizar).toHaveBeenCalledWith(9, expect.objectContaining({ nombre: 'Diplomado EIB' }));
    fixture.componentInstance.continuar();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Sin requisitos aún.');
  });
});
