import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ProgramaPreguntasComponent } from './preguntas';
import { PreguntaService } from '../../../../application/services/pregunta.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';

describe('ProgramaPreguntas', () => {
  it('carga, agrega con el orden siguiente y elimina al confirmar', async () => {
    const pregunta = (id: number, orden: number) => ({ id, idPrograma: 9, enunciado: `Pregunta ${id}`, orden, tipo: 'BOOLEANO', obligatoria: true, opciones: [], minimo: null, maximo: null, idPreguntaCondicion: null, valorCondicion: null });
    const servicio = {
      listarPorPrograma: vi.fn(() => of([pregunta(1, 1)])),
      crear: vi.fn(() => of(pregunta(2, 2))),
      eliminar: vi.fn(() => of(undefined)),
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: PreguntaService, useValue: servicio },
        { provide: ConfirmDialogService, useValue: { confirmar: () => Promise.resolve(true) } },
        { provide: ToastService, useValue: new ToastService() },
      ],
    });
    const fixture = TestBed.createComponent(ProgramaPreguntasComponent);
    fixture.componentRef.setInput('idPrograma', 9);
    fixture.detectChanges();
    const component = fixture.componentInstance;

    component.nuevaPregunta = '  Pregunta 2 ';
    component.agregarPregunta();
    expect(servicio.crear).toHaveBeenCalledWith({ idPrograma: 9, enunciado: 'Pregunta 2', orden: 2, tipo: 'TEXTO', obligatoria: true });

    await component.eliminarPregunta(component.preguntas()[0]);
    expect(component.preguntas().map(q => q.id)).toEqual([2]);

    // Selección condicional: exige opciones y el valor de la condición antes de enviar.
    servicio.crear.mockClear();
    component.nuevaPregunta = '¿Qué lenguas?';
    component.tipo = 'SELECCION_MULTIPLE';
    component.opciones = 'Quechua';
    component.agregarPregunta();
    component.opciones = ' Quechua \n\nAymara';
    component.idCondicion = 2;
    component.agregarPregunta();
    expect(servicio.crear).not.toHaveBeenCalled();
    expect(component.valoresCondicion()).toEqual(['SI', 'NO']);
    component.valorCondicion = 'SI';
    component.agregarPregunta();
    // La que queda tiene orden 2: la siguiente es 3 aunque solo haya una.
    expect(servicio.crear).toHaveBeenCalledWith({ idPrograma: 9, enunciado: '¿Qué lenguas?', orden: 3, tipo: 'SELECCION_MULTIPLE',
      obligatoria: true, opciones: ['Quechua', 'Aymara'], idPreguntaCondicion: 2, valorCondicion: 'SI' });
    expect(component.tipo).toBe('TEXTO');
  });
});
