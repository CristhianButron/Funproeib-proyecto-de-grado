import { TestBed } from '@angular/core/testing';
import { MiProgramaComponent } from './mi-programa';

describe('MiProgramaComponent', () => {
  it.each([
    [{ resultado: 'APROBADO' }, 'Aprobaste'],
    [{ resultado: 'REPROBADO' }, 'No aprobaste'],
    [{ resultado: 'ABANDONO' }, 'abandono'],
    [{ finalizado: true }, 'aún no se registró'],
    [{}, 'En curso'],
    [{ fechaInicio: '2099-01-01' }, 'Aún no empieza'],
  ])('dice cómo terminó o en qué va: %o', (cambio, esperado) => {
    const fixture = TestBed.createComponent(MiProgramaComponent);
    fixture.componentRef.setInput('programa', {
      idPostulacion: 1, nombrePrograma: 'Curso', tipo: 'CURSO', edicion: null, fechaInicio: '2025-02-01', fechaFin: '2025-11-30', finalizado: false, resultado: 'PENDIENTE',
      avance: { total: 0, aprobados: 0, reprobados: 0, enCurso: 0, sinInformacion: 0, porcentaje: null }, modulos: [], ...cambio,
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain(esperado);
  });
});
