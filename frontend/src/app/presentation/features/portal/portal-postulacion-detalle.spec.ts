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
});
