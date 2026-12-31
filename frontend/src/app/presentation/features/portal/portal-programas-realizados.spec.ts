import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import { PortalProgramasRealizadosComponent } from './portal-programas-realizados';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { MiPrograma } from '../../../domain/models/seguimiento.model';

const programa = (nombrePrograma: string, finalizado: boolean, resultado: string) => ({
  idPostulacion: nombrePrograma.length, nombrePrograma, tipo: 'CURSO', edicion: null, fechaInicio: '2025-02-01', fechaFin: '2025-11-30', finalizado, resultado,
  avance: { total: 0, aprobados: 0, reprobados: 0, enCurso: 0, sinInformacion: 0, porcentaje: null }, modulos: [],
}) as MiPrograma;

describe('PortalProgramasRealizadosComponent', () => {
  function texto(programas: Observable<MiPrograma[]>): string {
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: SeguimientoService, useValue: { misProgramas: () => programas } }] });
    const fixture = TestBed.createComponent(PortalProgramasRealizadosComponent);
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('muestra los terminados y los que ya tienen resultado, no los que cursa', () => {
    const t = texto(of([programa('Sin resultado', true, 'PENDIENTE'), programa('Con resultado', false, 'REPROBADO'), programa('Cursando ahora', false, 'PENDIENTE')]));
    expect(t).toContain('Sin resultado');
    expect(t).toContain('No aprobaste');
    expect(t).not.toContain('Cursando ahora');
  });

  it('distingue no tener ninguno de un error al cargar', () => {
    expect(texto(of([programa('Cursando ahora', false, 'PENDIENTE')]))).toContain('Todavía no terminaste');
    TestBed.resetTestingModule();
    expect(texto(throwError(() => new Error('falló')))).toContain('No se pudieron cargar');
  });
});
