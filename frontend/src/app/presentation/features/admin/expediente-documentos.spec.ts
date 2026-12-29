import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { AuthService } from '../../../application/services/auth.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { DocumentoResponse, EstadoDocumento } from '../../../domain/models/documento.model';
import { ExpedienteDocumentosComponent } from './expediente-documentos';

function documento(estado: EstadoDocumento, enlace: string | null = null): DocumentoResponse {
  const version = { numero: 1, tipo: enlace ? 'ENLACE' as const : 'PDF' as const, enlace, nombreArchivo: 'titulo.pdf', emisor: 'UMSS', fechaEmision: '2020-05-10', fechaCarga: '2026-12-28T10:00:00',
    nombreAutor: null, estado, motivo: null, nombreRevisor: null, fechaRevision: null };
  return { id: 7, idPostulacion: 5, idReqDocumento: 2, nombreReqDocumento: 'Título', categoria: null, rutaArchivo: 'x', tipo: version.tipo,
    fechaCarga: '2026-12-28', estado, motivo: null, puedeQuitarse: false, versiones: [version] };
}

describe('ExpedienteDocumentosComponent', () => {
  let servicio: { aprobar: ReturnType<typeof vi.fn>; observar: ReturnType<typeof vi.fn>; actualizarDatos: ReturnType<typeof vi.fn> };

  function crear(doc: DocumentoResponse, puedeEditar = true, estado = 'PENDIENTE') {
    servicio = { aprobar: vi.fn(() => of(documento('APROBADO'))), observar: vi.fn(() => of(documento('OBSERVADO'))),
      actualizarDatos: vi.fn(() => of(documento('PENDIENTE'))) };
    TestBed.configureTestingModule({
      providers: [
        { provide: DocumentoService, useValue: servicio },
        { provide: AuthService, useValue: { tienePermiso: () => puedeEditar, esAdmin: () => false } },
      ],
    });
    const fixture = TestBed.createComponent(ExpedienteDocumentosComponent);
    fixture.componentRef.setInput('documentos', [doc]);
    fixture.componentRef.setInput('estadoPostulacion', estado);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const boton = (texto: string) => [...el.querySelectorAll('button')].find(b => b.textContent?.trim() === texto) as HTMLButtonElement | undefined;
    return { fixture, el, boton };
  }

  it('no ofrece revisar a quien solo puede ver', () => {
    const { boton } = crear(documento('PENDIENTE'), false);
    expect(boton('Aprobar')).toBeUndefined();
    expect(boton('Observar')).toBeUndefined();
  });

  it('uno observado ya no se aprueba, y fuera de trámite no se observa', () => {
    expect(crear(documento('OBSERVADO')).boton('Aprobar')).toBeUndefined();
    TestBed.resetTestingModule();
    expect(crear(documento('PENDIENTE'), true, 'ACEPTADA').boton('Observar')).toBeUndefined();
  });

  it('observar exige escribir el motivo y avisa a la pantalla que lo contiene', async () => {
    const { fixture, el, boton } = crear(documento('PENDIENTE'));
    const revisado = vi.fn();
    fixture.componentInstance.revisado.subscribe(revisado);
    boton('Observar')!.click();
    fixture.detectChanges();
    expect(boton('Enviar observación')!.disabled).toBe(true);

    const campo = el.querySelector('textarea')!;
    campo.value = '  Falta el sello ';
    campo.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    boton('Enviar observación')!.click();

    expect(servicio.observar).toHaveBeenCalledWith(7, 'Falta el sello');
    expect(revisado).toHaveBeenCalled();
  });

  it('no abre un enlace que no sea una dirección web', () => {
    const abrir = vi.spyOn(window, 'open').mockReturnValue(null);
    crear(documento('PENDIENTE', 'javascript:alert(1)')).boton('Ver')!.click();
    expect(abrir).not.toHaveBeenCalled();
    abrir.mockRestore();
  });

  it('corregir los datos parte de los actuales, y una fecha vaciada se manda como null', async () => {
    const { fixture, el, boton } = crear(documento('PENDIENTE'));
    boton('Corregir datos')!.click();
    fixture.detectChanges();
    await fixture.whenStable();
    const fecha = el.querySelector('input[type=date]') as HTMLInputElement;
    expect(fecha.value).toBe('2020-05-10');
    fecha.value = '';
    fecha.dispatchEvent(new Event('input'));
    boton('Guardar datos')!.click();
    expect(servicio.actualizarDatos).toHaveBeenCalledWith(7, { emisor: 'UMSS', fechaEmision: null });
  });

  it('dice cuándo no se registró el autor', () => {
    expect(crear(documento('PENDIENTE')).el.textContent).toContain('autor no registrado');
  });
});
