import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ProgramaRevisionComponent } from './revision';
import { ProgramaService } from '../../../../application/services/programa.service';
import { ProgramaResponse } from '../../../../domain/models/programa.model';
import { RevisionPaso } from '../../../../domain/rules/configuracion-programa';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';

const programa = { id: 9, estado: 'BORRADOR' } as ProgramaResponse;
const listo: RevisionPaso = { id: 'datos', estado: 'listo', detalle: '20 cupos' };
const TITULOS = { datos: 'Datos', descripcion: 'Descripción', requisitos: 'Documentos', preguntas: 'Preguntas', criterios: 'Criterios', evaluadores: 'Evaluadores' };

describe('ProgramaRevisionComponent', () => {
  let cambiarEstado: ReturnType<typeof vi.fn>;
  let confirmar: ReturnType<typeof vi.fn>;

  function abrir(pasos: RevisionPaso[], confirma = true) {
    cambiarEstado = vi.fn(() => of({ ...programa, estado: 'ABIERTO' }));
    confirmar = vi.fn(() => Promise.resolve(confirma));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: ProgramaService, useValue: { cambiarEstado } },
        { provide: ConfirmDialogService, useValue: { confirmar } },
      ],
    });
    const fixture = TestBed.createComponent(ProgramaRevisionComponent);
    fixture.componentRef.setInput('programa', programa);
    fixture.componentRef.setInput('pasos', pasos);
    fixture.componentRef.setInput('titulos', TITULOS);
    fixture.detectChanges();
    return fixture;
  }

  function botonAbrir(raiz: HTMLElement): HTMLButtonElement {
    return [...raiz.querySelectorAll('button')].find(b => b.textContent?.includes('Abrir a postulaciones'))!;
  }

  it('si falta algo indispensable no deja abrir y dice por qué', () => {
    const html = abrir([listo, { id: 'criterios', estado: 'falta', detalle: 'Sin criterios activos' }]).nativeElement;
    expect(botonAbrir(html).disabled).toBe(true);
    expect(html.textContent).toContain('completa antes los pasos');
  });

  it('abre tras confirmar, recordando lo que convendría revisar', async () => {
    const fixture = abrir([listo, { id: 'descripcion', estado: 'recomendado', detalle: 'Sin módulos' }]);
    expect(botonAbrir(fixture.nativeElement).disabled).toBe(false);
    await fixture.componentInstance.cambiar('ABIERTO');
    expect(confirmar.mock.calls[0][0].mensaje).toContain('Descripción: Sin módulos');
    expect(cambiarEstado).toHaveBeenCalledWith(9, 'ABIERTO');
  });

  it('si no se confirma no cambia nada', async () => {
    await abrir([listo], false).componentInstance.cambiar('ABIERTO');
    expect(cambiarEstado).not.toHaveBeenCalled();
  });
});
