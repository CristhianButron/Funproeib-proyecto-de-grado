import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { HistorialEstadosComponent } from './historial-estados';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { CambioEstadoResponse } from '../../../domain/models/postulacion.model';

const creacion: CambioEstadoResponse = {
  estadoAnterior: null, estadoNuevo: 'INCOMPLETA', nombreUsuario: 'Ana Quispe', motivo: 'Postulación creada', fecha: '2026-12-20T09:05:00',
};
const aceptada: CambioEstadoResponse = {
  estadoAnterior: 'EVALUADA', estadoNuevo: 'ACEPTADA', nombreUsuario: 'Luis Rojas', motivo: 'Cumple el perfil', fecha: '2026-12-21T15:30:00',
};

describe('HistorialEstadosComponent', () => {
  let fixture: ComponentFixture<HistorialEstadosComponent>;
  let listarHistorial: ReturnType<typeof vi.fn>;

  function textoCon(respuesta: unknown): string {
    listarHistorial = vi.fn(() => respuesta);
    TestBed.configureTestingModule({
      imports: [HistorialEstadosComponent],
      providers: [{ provide: PostulacionService, useValue: { listarHistorial } }],
    });
    fixture = TestBed.createComponent(HistorialEstadosComponent);
    fixture.componentRef.setInput('idPostulacion', 7);
    fixture.componentRef.setInput('estadoActual', 'EVALUADA');
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('muestra solo el último cambio y despliega los anteriores, del más reciente al más antiguo', () => {
    const texto = textoCon(of([creacion, { ...creacion, estadoAnterior: 'INCOMPLETA', estadoNuevo: 'PENDIENTE', motivo: 'Entregada' }, aceptada]));
    expect(listarHistorial).toHaveBeenCalledWith(7);
    for (const dato of ['Evaluada', 'Aceptada', 'Luis Rojas', '21/12/2026 15:30', 'Cumple el perfil', 'Ver cambios anteriores (2)']) expect(texto).toContain(dato);
    expect(texto).not.toContain('Postulación creada');

    fixture.nativeElement.querySelector('button').click();
    fixture.detectChanges();
    const abierto = fixture.nativeElement.textContent;
    expect(abierto.indexOf('Cumple el perfil')).toBeLessThan(abierto.indexOf('Entregada'));
    expect(abierto.indexOf('Entregada')).toBeLessThan(abierto.indexOf('Postulación creada'));
    expect(abierto).not.toContain('anterior al registro');
  });

  it('un cambio automático se atribuye al Sistema', () => {
    expect(textoCon(of([{ ...creacion, nombreUsuario: null }]))).toContain('Sistema');
  });

  it('avisa si la postulación es anterior al historial, con o sin cambios posteriores', () => {
    expect(textoCon(of([]))).toContain('anterior al registro');
    TestBed.resetTestingModule();
    expect(textoCon(of([aceptada]))).toContain('anterior al registro');
  });

  it('si falla la carga muestra el error y no el aviso de postulación antigua', () => {
    const texto = textoCon(throwError(() => new Error('sin conexión')));
    expect(texto).toContain('No se pudo cargar');
    expect(texto).not.toContain('anterior al registro');
  });

  it('vuelve a pedir el historial cuando cambia el estado', () => {
    textoCon(of([creacion]));
    fixture.componentRef.setInput('estadoActual', 'ACEPTADA');
    fixture.detectChanges();
    expect(listarHistorial).toHaveBeenCalledTimes(2);
  });
});
