import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../../application/services/auth.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { ToastService } from '../../shared/services/toast.service';
import { BeneficiariosComponent } from './beneficiarios';

describe('BeneficiariosComponent: documentos de cada beneficiario', () => {
  const version = (numero: number, motivo: string | null) => ({ numero, tipo: 'PDF', enlace: null, nombreArchivo: 'titulo.pdf', emisor: null, fechaEmision: null,
    fechaCarga: '2026-12-28T10:00:00', nombreAutor: 'Ana Quispe', estado: motivo ? 'OBSERVADO' : 'APROBADO', motivo, nombreRevisor: null, fechaRevision: null });
  const documento = { id: 7, idPostulacion: 5, nombreReqDocumento: 'Título', categoria: null, tipo: 'PDF', estado: 'APROBADO', motivo: null,
    versiones: [version(1, 'Falta el sello'), version(2, null)] };

  function crear(listarPorPostulacion = vi.fn((_id: number) => of([documento]))) {
    const beneficiario = (id: number, nombrePostulante: string) => ({ id, nombrePostulante, fechaPostulacion: '2026-12-01', estado: 'ACEPTADA', estadoAprovechamiento: 'PENDIENTE' });
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: { get: () => '1' } } } },
        { provide: ProgramaService, useValue: { listarTodos: () => of([]) } },
        { provide: PostulacionService, useValue: { listarPorPrograma: () => of([beneficiario(5, 'Ana Quispe'), beneficiario(6, 'Luis Rojas')]) } },
        { provide: SeguimientoService, useValue: { listarPorPrograma: () => of([]) } },
        { provide: DocumentoService, useValue: { listarPorPostulacion } },
        { provide: AuthService, useValue: { tienePermiso: () => false, esAdmin: () => false } },
      ],
    });
    const fixture = TestBed.createComponent(BeneficiariosComponent);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const pulsar = (nombre: string) => {
      (el.querySelector(`button[aria-label="Documentos de ${nombre}"]`) as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { el, pulsar, listarPorPostulacion };
  }

  it('despliega los documentos con su historial cerrado, de una persona a la vez', () => {
    const { el, pulsar, listarPorPostulacion } = crear();
    expect(listarPorPostulacion).not.toHaveBeenCalled();
    pulsar('Ana Quispe');
    expect(listarPorPostulacion).toHaveBeenLastCalledWith(5);
    expect(el.querySelector('details')!.open).toBe(false);
    expect(el.textContent).toContain('Falta el sello');

    pulsar('Luis Rojas');
    expect(listarPorPostulacion).toHaveBeenLastCalledWith(6);
    expect(el.querySelectorAll('app-expediente-documentos').length).toBe(1);
    pulsar('Luis Rojas');
    expect(el.querySelector('app-expediente-documentos')).toBeNull();
  });

  it('si no se pudieron cargar, avisa y no queda desplegado', () => {
    const { el, pulsar } = crear(vi.fn((_id: number) => throwError(() => ({}))));
    pulsar('Ana Quispe');
    expect(TestBed.inject(ToastService).mensaje()).toContain('No se pudieron cargar los documentos');
    expect(el.textContent).not.toContain('Cargando documentos');
  });
});

const postulacion = (id: number, nombrePostulante: string) => ({ id, nombrePostulante, fechaPostulacion: '2026-12-28', estado: 'ACEPTADA', estadoAprovechamiento: 'PENDIENTE' });

describe('BeneficiariosComponent: buscador por nombre', () => {
  function abrir() {
    TestBed.configureTestingModule({
      imports: [BeneficiariosComponent],
      providers: [
        provideRouter([]),
        { provide: ProgramaService, useValue: { listarTodos: () => of([]) } },
        { provide: PostulacionService, useValue: { listarPorPrograma: () => of([postulacion(1, 'Ana Rojas'), postulacion(2, 'Luis Mamani')]) } },
        { provide: SeguimientoService, useValue: { listarPorPrograma: () => of([]) } },
        { provide: DocumentoService, useValue: {} },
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
