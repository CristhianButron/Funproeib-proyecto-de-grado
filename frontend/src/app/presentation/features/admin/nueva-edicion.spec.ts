import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import type { Mock } from 'vitest';
import { NuevaEdicionComponent } from './nueva-edicion';
import { ProgramaService } from '../../../application/services/programa.service';
import { ProgramaResponse } from '../../../domain/models/programa.model';

const original = { id: 4, nombre: 'Diplomado EIB', edicion: '2026', cuposDisponibles: 30 } as ProgramaResponse;
const copia = { ...original, id: 9, edicion: '2099' };
const valida = { edicion: ' 2099 ', fechaInicio: '2099-02-01', fechaFin: '2099-06-30', cuposDisponibles: 25 };

describe('NuevaEdicionComponent', () => {
  let fixture: ComponentFixture<NuevaEdicionComponent>;
  let crearNuevaEdicion: ReturnType<typeof vi.fn>;
  let creada: Mock<(copia: ProgramaResponse) => void>;

  function abrir(respuesta: unknown = of(copia)): NuevaEdicionComponent {
    crearNuevaEdicion = vi.fn(() => respuesta);
    creada = vi.fn<(copia: ProgramaResponse) => void>();
    TestBed.configureTestingModule({
      imports: [NuevaEdicionComponent],
      providers: [{ provide: ProgramaService, useValue: { crearNuevaEdicion } }],
    });
    fixture = TestBed.createComponent(NuevaEdicionComponent);
    fixture.componentRef.setInput('programa', original);
    fixture.componentInstance.creada.subscribe(creada);
    fixture.detectChanges();
    return fixture.componentInstance;
  }

  it('propone los cupos del original y pide edición y fechas nuevas', () => {
    expect(abrir().form).toEqual({ edicion: '', fechaInicio: '', fechaFin: '', cuposDisponibles: 30 });
  });

  it('envía los datos al programa de origen y avisa cuál es la copia', () => {
    const c = abrir();
    c.form = { ...valida };
    c.crear();
    expect(crearNuevaEdicion).toHaveBeenCalledWith(4, { ...valida, edicion: '2099' });
    expect(creada).toHaveBeenCalledWith(copia);
  });

  it.each([
    [{ edicion: ' ' }, 'Completa'],
    [{ fechaInicio: '' }, 'Completa'],
    [{ cuposDisponibles: 0 }, 'cupos'],
    [{ fechaFin: '2099-01-01' }, 'anterior a la de inicio'],
    [{ fechaInicio: '2020-01-01', fechaFin: '2020-02-01' }, 'anterior a hoy'],
  ])('no envía datos inválidos: %o', (cambio, mensaje) => {
    const c = abrir();
    c.form = { ...valida, ...cambio };
    c.crear();
    fixture.detectChanges();
    expect(crearNuevaEdicion).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelector('[role=alert]').textContent).toContain(mensaje);
  });

  it('si el servidor la rechaza muestra el motivo y permite reintentar', () => {
    const c = abrir(throwError(() => ({ mensaje: 'Ya existe la edición 2099 de este programa' })));
    c.form = { ...valida };
    c.crear();
    expect(c.error()).toContain('Ya existe');
    expect(c.guardando()).toBe(false);
    expect(creada).not.toHaveBeenCalled();
  });
});
