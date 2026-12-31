import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ResultadoProgramaComponent } from './resultado-programa';
import { AuthService } from '../../../application/services/auth.service';
import { PostulacionService } from '../../../application/services/postulacion.service';

describe('ResultadoProgramaComponent', () => {
  function crear(fechaFin: string, puedeEditar = true) {
    const registrarAprovechamiento = vi.fn((id: number, estado: string) => of({ id, estadoAprovechamiento: estado }));
    TestBed.configureTestingModule({
      providers: [
        { provide: PostulacionService, useValue: { registrarAprovechamiento } },
        { provide: AuthService, useValue: { tienePermiso: () => puedeEditar } },
      ],
    });
    const fixture = TestBed.createComponent(ResultadoProgramaComponent);
    fixture.componentRef.setInput('postulacion', { id: 4, estadoAprovechamiento: 'PENDIENTE' });
    fixture.componentRef.setInput('programa', { fechaFin });
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;
    return { fixture, el, registrarAprovechamiento, boton: (t: string) => [...el.querySelectorAll('button')].find(b => b.textContent === t)! };
  }

  it('antes de que termine el programa solo permite abandono y dice desde cuándo se puede aprobar', () => {
    const { el, boton } = crear('2099-05-10');
    expect([boton('Aprobado').disabled, boton('Reprobado').disabled, boton('Abandono').disabled]).toEqual([true, true, false]);
    expect(el.textContent).toContain('desde el 10/05/2099');
  });

  it('con el programa terminado guarda el resultado y avisa a la ficha', () => {
    const { fixture, boton, registrarAprovechamiento } = crear('2025-05-10');
    const recibido = vi.fn();
    fixture.componentInstance.actualizado.subscribe(recibido);
    boton('Aprobado').click();
    expect(registrarAprovechamiento).toHaveBeenCalledWith(4, 'APROBADO');
    expect(recibido).toHaveBeenCalledWith({ id: 4, estadoAprovechamiento: 'APROBADO' });
  });

  it('sin permiso solo muestra el resultado', () => {
    const { el } = crear('2025-05-10', false);
    expect(el.textContent).toContain('Pendiente');
    expect(el.querySelectorAll('button')).toHaveLength(0);
  });
});
