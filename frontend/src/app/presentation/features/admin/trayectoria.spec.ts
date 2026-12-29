import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { TrayectoriaComponent } from './trayectoria';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { ParticipacionResponse } from '../../../domain/models/seguimiento.model';

const resumen = { total: 2, aprobados: 1, reprobados: 0, enCurso: 0, sinInformacion: 1, porcentaje: 50 };
const actual: ParticipacionResponse = {
  idPostulacion: 7, idUsuario: 3, nombrePrograma: 'Curso EIB', tipo: 'CURSO', edicion: '2026',
  fechaInicio: '2026-01-01', fechaFin: '2026-06-01', estadoAprovechamiento: 'PENDIENTE', resumen,
};
const anterior: ParticipacionResponse = { ...actual, idPostulacion: 4, edicion: null, nombrePrograma: 'Taller viejo', resumen: { ...resumen, total: 0, porcentaje: null } };

describe('TrayectoriaComponent', () => {
  function abrir(respuesta: unknown) {
    TestBed.configureTestingModule({
      imports: [TrayectoriaComponent],
      providers: [provideRouter([]), { provide: SeguimientoService, useValue: { listarPorUsuario: () => respuesta } }],
    });
    const fixture = TestBed.createComponent(TrayectoriaComponent);
    fixture.componentRef.setInput('idUsuario', 3);
    fixture.componentRef.setInput('idPostulacion', 7);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('lista cada programa con su avance y enlaza solo a las otras fichas', () => {
    const html = abrir(of([actual, anterior]));
    for (const dato of ['Curso EIB · Edición 2026', '(esta ficha)', 'avance 50 %', 'Taller viejo', 'sin módulos']) expect(html.textContent).toContain(dato);
    expect(html.querySelectorAll('a')).toHaveLength(1);
  });

  it('avisa si no se pudo cargar', () => {
    expect(abrir(throwError(() => new Error('sin conexión'))).textContent).toContain('No se pudo cargar');
  });
});
