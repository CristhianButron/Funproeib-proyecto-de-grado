import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { PortalPostulacionDetalleComponent } from './portal-postulacion-detalle';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { ReqDocumentoService } from '../../../application/services/reqdoc.service';
import { PreguntaService, RespuestaService } from '../../../application/services/pregunta.service';

describe('PortalPostulacionDetalleComponent - resultado', () => {
  function textoCon(estado: string): string {
    const vacio = () => of([]);
    TestBed.configureTestingModule({
      imports: [PortalPostulacionDetalleComponent],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => '7' } } } },
        { provide: PostulacionService, useValue: { obtenerPorId: () => of({ id: 7, idPrograma: 3, nombrePrograma: 'Taller', estado }) } },
        { provide: DocumentoService, useValue: { listarPorPostulacion: vacio } },
        { provide: ReqDocumentoService, useValue: { listarPorPrograma: vacio } },
        { provide: PreguntaService, useValue: { listarPorPrograma: vacio } },
        { provide: RespuestaService, useValue: { listarPorPostulacion: vacio } },
      ],
    });
    const fixture = TestBed.createComponent(PortalPostulacionDetalleComponent);
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('aceptada: felicita, sin mostrar puntajes', () => {
    const texto = textoCon('ACEPTADA');
    expect(texto).toContain('fue aceptada');
    expect(texto).not.toMatch(/puntaje/i);
  });

  it('rechazada: comunica la decisión, sin mostrar puntajes', () => {
    const texto = textoCon('RECHAZADA');
    expect(texto).toContain('no fue aceptada');
    expect(texto).not.toMatch(/puntaje/i);
  });

  it('evaluada sin decisión: avisa que falta decidir', () => {
    expect(textoCon('EVALUADA')).toContain('Falta la decisión final');
  });

  it('pendiente: no anuncia ningún resultado', () => {
    expect(textoCon('PENDIENTE')).not.toContain('aceptada');
  });
});

describe('PortalPostulacionDetalleComponent - corrección', () => {
  const requisito = { id: 1, nombreDocumento: 'Título', obligatorio: true, tipoPermitido: 'PDF' };
  const observado = {
    id: 9, idReqDocumento: 1, nombreReqDocumento: 'Título', tipo: 'PDF', estado: 'OBSERVADO', motivo: 'Falta el sello',
    versiones: [{ numero: 1, tipo: 'PDF', estado: 'OBSERVADO', emisor: 'Universidad X', fechaEmision: '2020-05-10', fechaCarga: '2026-12-29T10:00:00' }],
  };

  function abrir(documentos: unknown) {
    const vacio = () => of([]);
    const subirArchivo = vi.fn(() => new Subject());
    TestBed.configureTestingModule({
      imports: [PortalPostulacionDetalleComponent],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => '7' } } } },
        { provide: PostulacionService, useValue: { obtenerPorId: () => of({ id: 7, idPrograma: 3, nombrePrograma: 'Taller', estado: 'INCOMPLETA' }) } },
        { provide: DocumentoService, useValue: { listarPorPostulacion: () => documentos, subirArchivo } },
        { provide: ReqDocumentoService, useValue: { listarPorPrograma: () => of([requisito]) } },
        { provide: PreguntaService, useValue: { listarPorPrograma: vacio } },
        { provide: RespuestaService, useValue: { listarPorPostulacion: vacio } },
      ],
    });
    const fixture = TestBed.createComponent(PortalPostulacionDetalleComponent);
    fixture.detectChanges();
    return { fixture, subirArchivo };
  }

  it('parte del emisor y la fecha observados aunque los documentos lleguen después que los requisitos', async () => {
    const documentos = new Subject<unknown[]>();
    const { fixture, subirArchivo } = abrir(documentos);
    documentos.next([observado]);
    documentos.complete();
    fixture.detectChanges();
    await fixture.whenStable();

    const html: HTMLElement = fixture.nativeElement;
    expect(html.querySelector<HTMLInputElement>('input[placeholder^="Ej.: Universidad"]')!.value).toBe('Universidad X');
    expect(html.querySelector<HTMLInputElement>('input[type=date]')!.value).toBe('2020-05-10');

    const archivo = new File(['x'], 'titulo.pdf');
    fixture.componentInstance.archivos[1] = archivo;
    fixture.componentInstance.subirArchivo(requisito as never);
    expect(subirArchivo).toHaveBeenCalledWith(7, 1, archivo, { emisor: 'Universidad X', fechaEmision: '2020-05-10' });
  });

  it('avisa si no se pudieron cargar los documentos, en vez de pedirlos de nuevo', () => {
    const { fixture } = abrir(throwError(() => new Error('sin conexión')));
    expect(fixture.componentInstance.mensaje()).toContain('No se pudieron cargar los documentos');
    expect(fixture.nativeElement.querySelector('input[type=file]')).toBeNull();
  });
});
