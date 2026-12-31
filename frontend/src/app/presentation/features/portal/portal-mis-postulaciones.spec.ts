import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { PortalMisPostulacionesComponent } from './portal-mis-postulaciones';
import { AuthService } from '../../../application/services/auth.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { MiPrograma } from '../../../domain/models/seguimiento.model';

const programa: MiPrograma = {
  idPostulacion: 1, nombrePrograma: 'Diplomado EIB', tipo: 'DIPLOMADO', edicion: '2025', fechaInicio: '2025-02-01', fechaFin: '2025-11-30',
  finalizado: true, resultado: 'APROBADO', avance: { total: 2, aprobados: 1, reprobados: 0, enCurso: 0, sinInformacion: 1, porcentaje: 50 },
  modulos: [{ nombre: 'Lengua', estado: 'APROBADO' }, { nombre: 'Didáctica', estado: 'SIN_INFORMACION' }],
};
const po = (id: number, nombrePrograma: string, estado: string) => ({ id, nombrePrograma, estado, fechaPostulacion: '2026-12-01' });

describe('PortalMisPostulacionesComponent', () => {
  function texto(postulaciones: unknown, programas: MiPrograma[]): string {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { usuario: () => ({ id: 3 }) } },
        { provide: PostulacionService, useValue: { listarPorUsuario: () => postulaciones } },
        { provide: SeguimientoService, useValue: { misProgramas: () => of(programas) } },
      ],
    });
    const fixture = TestBed.createComponent(PortalMisPostulacionesComponent);
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('separa lo que está en trámite, los programas de la persona y lo no aceptado', () => {
    const t = texto(of([po(1, 'Diplomado EIB', 'ACEPTADA'), po(2, 'Taller', 'INCOMPLETA'), po(3, 'Curso', 'RECHAZADA')]), [programa]);
    for (const dato of ['En trámite', 'Te falta completarla', 'Completar', 'Mis programas', 'Aprobaste', '1 de 2 módulos aprobados', 'Sin registrar', 'No aceptadas']) expect(t).toContain(dato);
    expect(t.match(/Diplomado EIB/g)).toHaveLength(1);
  });

  it.each([
    [{ resultado: 'REPROBADO' }, 'No aprobaste'],
    [{ resultado: 'ABANDONO' }, 'abandono'],
    [{ resultado: 'PENDIENTE' }, 'aún no se registró'],
    [{ resultado: 'PENDIENTE', finalizado: false }, 'En curso'],
    [{ resultado: 'PENDIENTE', finalizado: false, fechaInicio: '2099-01-01' }, 'Aún no empieza'],
  ])('dice cómo terminó o en qué va: %o', (cambio, esperado) => {
    expect(texto(of([po(1, 'Diplomado EIB', 'ACEPTADA')]), [{ ...programa, ...cambio } as MiPrograma])).toContain(esperado);
  });

  it('un programa sin módulos no muestra avance', () => {
    expect(texto(of([po(1, 'X', 'ACEPTADA')]), [{ ...programa, modulos: [], avance: { ...programa.avance, total: 0, porcentaje: null } }])).not.toContain('módulos');
  });

  it('distingue no tener postulaciones de un error al cargar', () => {
    expect(texto(of([]), [])).toContain('Todavía no postulaste');
    expect(texto(throwError(() => new Error('falló')), [])).toContain('No se pudo cargar');
  });
});
