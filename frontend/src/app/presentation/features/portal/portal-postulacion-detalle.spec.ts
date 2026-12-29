import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { of } from 'rxjs';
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

  it('incompleta: abre en lo primero que falta y lo enumera en la revisión', () => {
    const lista = (x: unknown[]) => () => of(x);
    TestBed.configureTestingModule({
      imports: [PortalPostulacionDetalleComponent],
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => '7' } } } },
        { provide: PostulacionService, useValue: { obtenerPorId: () => of({ id: 7, idPrograma: 3, nombrePrograma: 'Taller', estado: 'INCOMPLETA' }) } },
        { provide: DocumentoService, useValue: { listarPorPostulacion: lista([{ id: 1, idReqDocumento: 10 }]) } },
        { provide: ReqDocumentoService, useValue: { listarPorPrograma: lista([{ id: 10, nombreDocumento: 'Título', obligatorio: true }, { id: 11, nombreDocumento: 'Aval', obligatorio: false }]) } },
        { provide: PreguntaService, useValue: { listarPorPrograma: lista([{ id: 20, enunciado: '¿Por qué postulas?', tipo: 'TEXTO', obligatoria: true, opciones: [], idPreguntaCondicion: null }]) } },
        { provide: RespuestaService, useValue: { listarPorPostulacion: lista([]) } },
      ],
    });
    const fixture = TestBed.createComponent(PortalPostulacionDetalleComponent);
    fixture.detectChanges();
    const c = fixture.componentInstance;
    expect(c.paso()).toBe('preguntas');
    expect(c.pasos().map(p => p.detalle)).toEqual(['Completo', 'Falta 1', 'Por completar']);
    c.siguiente();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Te falta:');
    expect(fixture.nativeElement.textContent).not.toContain('Aval');
  });
});
