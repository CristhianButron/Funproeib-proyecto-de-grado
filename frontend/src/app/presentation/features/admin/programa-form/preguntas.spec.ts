import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ProgramaPreguntasComponent } from './preguntas';
import { PreguntaService } from '../../../../application/services/pregunta.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';

describe('ProgramaPreguntas', () => {
  it('carga, agrega con el orden siguiente y elimina al confirmar', async () => {
    const pregunta = (id: number, orden: number) => ({ id, idPrograma: 9, enunciado: `Pregunta ${id}`, orden });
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
    expect(servicio.crear).toHaveBeenCalledWith({ idPrograma: 9, enunciado: 'Pregunta 2', orden: 2 });

    await component.eliminarPregunta(component.preguntas()[0]);
    expect(component.preguntas().map(q => q.id)).toEqual([2]);
  });
});
