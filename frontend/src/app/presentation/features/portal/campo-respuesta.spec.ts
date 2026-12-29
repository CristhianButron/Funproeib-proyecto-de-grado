import { TestBed } from '@angular/core/testing';
import { CampoRespuestaComponent } from './campo-respuesta';
import { PreguntaResponse, TipoRespuesta } from '../../../domain/models/pregunta.model';

describe('CampoRespuestaComponent', () => {
  function crear(tipo: TipoRespuesta, valor = '') {
    const pregunta: PreguntaResponse = {
      id: 1, idPrograma: 9, enunciado: '¿Qué lenguas hablas?', orden: 1, tipo, obligatoria: true, opciones: ['Quechua', 'Aymara'],
      minimo: null, maximo: null, idPreguntaCondicion: null, valorCondicion: null,
    };
    const fixture = TestBed.createComponent(CampoRespuestaComponent);
    fixture.componentRef.setInput('pregunta', pregunta);
    fixture.componentRef.setInput('valor', valor);
    fixture.detectChanges();
    return fixture;
  }

  it.each([
    ['TEXTO', 'textarea', 1], ['NUMERO', 'input[inputmode=decimal]', 1], ['FECHA', 'input[type=date]', 1],
    ['BOOLEANO', 'input[type=radio]', 2], ['SELECCION_UNICA', 'input[type=radio]', 2], ['SELECCION_MULTIPLE', 'input[type=checkbox]', 2],
  ] as [TipoRespuesta, string, number][])('%s usa su propio control', (tipo, selector, cantidad) => {
    expect(crear(tipo).nativeElement.querySelectorAll(selector).length).toBe(cantidad);
  });

  it('la selección múltiple marca lo guardado y junta una opción por línea', () => {
    const fixture = crear('SELECCION_MULTIPLE', 'Quechua');
    const [quechua, aymara] = fixture.nativeElement.querySelectorAll('input');
    expect([quechua.checked, aymara.checked]).toEqual([true, false]);
    aymara.click();
    expect(fixture.componentInstance.valor()).toBe('Quechua\nAymara');
    quechua.click();
    expect(fixture.componentInstance.valor()).toBe('Aymara');
  });
});
