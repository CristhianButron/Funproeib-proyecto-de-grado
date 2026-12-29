import { TestBed } from '@angular/core/testing';
import { ProgramaDescripcionComponent } from './descripcion';
import { ProgramaRequest } from '../../../../domain/models/programa.model';

describe('ProgramaDescripcionComponent', () => {
  it('agrega, reordena y quita módulos sin perder su id', () => {
    const form = { modulos: [{ id: 1, nombre: 'Uno' }, { id: 2, nombre: 'Dos' }] } as ProgramaRequest;
    const fixture = TestBed.createComponent(ProgramaDescripcionComponent);
    fixture.componentRef.setInput('form', form);
    const c = fixture.componentInstance;

    c.nuevoModulo = ' Tres ';
    c.agregarModulo();
    c.mover(0, 1);
    expect(form.modulos).toEqual([{ id: 2, nombre: 'Dos' }, { id: 1, nombre: 'Uno' }, { nombre: 'Tres' }]);
    c.quitarModulo(0);
    expect(form.modulos).toEqual([{ id: 1, nombre: 'Uno' }, { nombre: 'Tres' }]);
  });
});
