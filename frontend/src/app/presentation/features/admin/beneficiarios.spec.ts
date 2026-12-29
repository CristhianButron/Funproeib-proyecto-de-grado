import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { BeneficiariosComponent } from './beneficiarios';
import { ProgramaService } from '../../../application/services/programa.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { AuthService } from '../../../application/services/auth.service';

const postulacion = (id: number, nombrePostulante: string) => ({ id, nombrePostulante, fechaPostulacion: '2026-12-28', estado: 'ACEPTADA', estadoAprovechamiento: 'PENDIENTE' });

describe('BeneficiariosComponent', () => {
  function abrir() {
    TestBed.configureTestingModule({
      imports: [BeneficiariosComponent],
      providers: [
        provideRouter([]),
        { provide: ProgramaService, useValue: { listarTodos: () => of([]) } },
        { provide: PostulacionService, useValue: { listarPorPrograma: () => of([postulacion(1, 'Ana Rojas'), postulacion(2, 'Luis Mamani')]) } },
        { provide: SeguimientoService, useValue: { listarPorPrograma: () => of([]) } },
        { provide: AuthService, useValue: { tienePermiso: () => false } },
      ],
    });
    const fixture = TestBed.createComponent(BeneficiariosComponent);
    fixture.componentInstance.onProgramaChange(1);
    fixture.detectChanges();
    const html: HTMLElement = fixture.nativeElement;
    return {
      fixture,
      html,
      nombres: () => [...html.querySelectorAll('tbody td:first-child')].map(td => td.textContent?.trim()),
      escribir: (texto: string) => {
        const campo = html.querySelector<HTMLInputElement>('input[placeholder^="Buscar beneficiario"]')!;
        campo.value = texto;
        campo.dispatchEvent(new Event('input'));
        fixture.detectChanges();
      },
    };
  }

  it('filtra la lista mientras se escribe y la recupera al borrar', () => {
    const { nombres, escribir } = abrir();
    expect(nombres()).toEqual(['Ana Rojas', 'Luis Mamani']);
    escribir(' MAMANI ');
    expect(nombres()).toEqual(['Luis Mamani']);
    escribir('');
    expect(nombres()).toEqual(['Ana Rojas', 'Luis Mamani']);
  });

  it('avisa si nadie coincide y limpia la búsqueda al cambiar de programa', () => {
    const { fixture, html, nombres, escribir } = abrir();
    escribir('zzz');
    expect(html.textContent).toContain('Ningún beneficiario coincide con "zzz"');
    fixture.componentInstance.onProgramaChange(2);
    fixture.detectChanges();
    expect(nombres()).toEqual(['Ana Rojas', 'Luis Mamani']);
  });
});
