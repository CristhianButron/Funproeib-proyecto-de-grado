import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { CorreosComponent } from './correos';
import { CorreoService } from '../../../application/services/correo.service';
import { CorreoResponse } from '../../../domain/models/correo.model';
import { ConfirmDialogService } from '../../shared/services/confirm-dialog.service';

const enviado: CorreoResponse = {
  id: 1, tipo: 'RESULTADO_POSTULACION', destinatario: 'ana@correo.com', asunto: 'Resultado', estado: 'ENVIADO', intentos: 2,
  creado: '2026-12-28T09:00:00', ultimoIntento: null, proximoIntento: null, enviado: '2026-12-28T09:05:00', error: null, puedeReintentarse: false,
};
const fallido: CorreoResponse = { ...enviado, id: 2, estado: 'FALLIDO', enviado: null, error: 'Servicio caído', puedeReintentarse: true };

describe('CorreosComponent', () => {
  let listar: ReturnType<typeof vi.fn>;
  let reintentar: ReturnType<typeof vi.fn>;

  function abrir(respuesta: unknown = of({ contenido: [enviado, fallido], pagina: 0, tamano: 20, totalElementos: 2, totalPaginas: 1 }), confirma = true) {
    listar = vi.fn(() => respuesta);
    reintentar = vi.fn(() => of({ ...fallido, estado: 'PENDIENTE' }));
    const resumen = () => of({ PENDIENTE: 0, ENVIANDO: 0, ENVIADO: 1, FALLIDO: 1, REEMPLAZADO: 0, SIMULADO: 0 });
    TestBed.configureTestingModule({
      imports: [CorreosComponent],
      providers: [
        provideRouter([]),
        { provide: CorreoService, useValue: { listar, reintentar, resumen } },
        { provide: ConfirmDialogService, useValue: { confirmar: () => Promise.resolve(confirma) } },
      ],
    });
    const fixture = TestBed.createComponent(CorreosComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('muestra estado, intentos y motivo, y solo deja reintentar los fallidos', () => {
    const html: HTMLElement = abrir().nativeElement;
    for (const dato of ['Resultado de postulación · ana@correo.com', '2 intentos', 'Enviado 28/12/2026 09:05', 'Servicio caído', 'Fallido (1)']) {
      expect(html.textContent).toContain(dato);
    }
    expect([...html.querySelectorAll('li button')].filter(b => b.textContent?.includes('Reintentar'))).toHaveLength(1);
  });

  it('filtrar vuelve a la primera página', () => {
    const c = abrir().componentInstance;
    c.numero.set(3);
    c.filtrar('FALLIDO');
    expect(listar).toHaveBeenLastCalledWith(0, 20, 'FALLIDO');
  });

  it('reintenta solo si se confirma', async () => {
    await abrir().componentInstance.reintentar(fallido);
    expect(reintentar).toHaveBeenCalledWith(2);
    TestBed.resetTestingModule();
    await abrir(undefined, false).componentInstance.reintentar(fallido);
    expect(reintentar).not.toHaveBeenCalled();
  });

  it('avisa si no se pudo cargar', () => {
    expect(abrir(throwError(() => new Error('sin conexión'))).nativeElement.textContent).toContain('No se pudieron cargar');
  });
});
