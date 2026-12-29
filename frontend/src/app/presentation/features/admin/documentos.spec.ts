import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { DocumentoService } from '../../../application/services/documento.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { DocumentoEncontrado } from '../../../domain/models/documento.model';
import { DocumentosComponent } from './documentos';

function documento(cambios: Partial<DocumentoEncontrado> = {}): DocumentoEncontrado {
  return { id: 7, nombreDocumento: 'Título', categoria: null, tipo: 'PDF', nombreArchivo: 'titulo.pdf', enlace: null, emisor: null, fechaEmision: null,
    fechaCarga: '2026-12-28', numeroVersion: 1, estado: 'PENDIENTE', idPostulacion: 5, idUsuario: 3, nombrePostulante: 'Ana Quispe', ci: '123', nombrePrograma: 'Taller',
    edicion: null, ...cambios };
}

describe('DocumentosComponent', () => {
  let servicio: Record<string, ReturnType<typeof vi.fn>>;

  async function crear(docs: DocumentoEncontrado[], totalPaginas = 1) {
    servicio = {
      buscar: vi.fn((_f: unknown, pagina: number) => of({ contenido: docs, pagina, tamano: 20, totalElementos: docs.length, totalPaginas })),
      registrarConsultaDeEnlace: vi.fn(() => of(undefined)),
      obtenerArchivo: vi.fn(() => of(new Blob(['x']))),
    };
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: DocumentoService, useValue: servicio },
        { provide: ProgramaService, useValue: { listarTodos: () => of([]) } },
      ],
    });
    const fixture = TestBed.createComponent(DocumentosComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const pulsar = (texto: string) => {
      ([...el.querySelectorAll('button')].find(b => b.textContent?.trim() === texto) as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { fixture, el, pulsar };
  }

  it('busca desde la primera página y, al pasar de página, conserva lo buscado y no lo que se está escribiendo', async () => {
    const { fixture, pulsar } = await crear([documento()], 3);
    fixture.componentInstance.filtro.texto = 'ana';
    pulsar('Buscar');
    expect(servicio['buscar']).toHaveBeenLastCalledWith({ texto: 'ana' }, 0, 20);
    fixture.componentInstance.filtro.texto = 'otra cosa';
    pulsar('Siguiente');
    expect(servicio['buscar']).toHaveBeenLastCalledWith({ texto: 'ana' }, 1, 20);
    pulsar('Limpiar');
    expect(servicio['buscar']).toHaveBeenLastCalledWith({}, 0, 20);
  });

  it('muestra lo antiguo como sin clasificar y avisa cuando no hay resultados', async () => {
    expect((await crear([documento()])).el.textContent).toContain('Sin clasificar');
    TestBed.resetTestingModule();
    expect((await crear([])).el.textContent).toContain('Ningún documento coincide');
  });

  it('un enlace se registra antes de abrirse; si no se pudo registrar, no se abre', async () => {
    const abrir = vi.spyOn(window, 'open').mockReturnValue(null);
    const { pulsar } = await crear([documento({ tipo: 'ENLACE', enlace: 'https://ejemplo.com' })]);
    servicio['registrarConsultaDeEnlace'].mockReturnValueOnce(throwError(() => ({})));
    pulsar('Ver');
    expect(abrir).not.toHaveBeenCalled();
    pulsar('Ver');
    expect(abrir).toHaveBeenCalledWith('https://ejemplo.com', '_blank', 'noopener');
    abrir.mockRestore();
  });

  it('descargar se pide como descarga, no como consulta', async () => {
    URL.createObjectURL = vi.fn(() => 'blob:x');
    URL.revokeObjectURL = vi.fn();
    const { pulsar } = await crear([documento()]);
    pulsar('Descargar');
    expect(servicio['obtenerArchivo']).toHaveBeenCalledWith(7, 'DESCARGA', undefined);
  });

  it('al hacer clic despliega el historial de ese documento, y cada versión se abre por su número', async () => {
    const abrir = vi.spyOn(window, 'open').mockReturnValue(null);
    URL.createObjectURL = vi.fn(() => 'blob:x');
    const version = (numero: number, motivo: string | null) => ({ numero, tipo: 'PDF', enlace: null, nombreArchivo: `v${numero}.pdf`, emisor: null, fechaEmision: null,
      fechaCarga: '2026-12-28T10:00:00', nombreAutor: 'Ana Quispe', estado: motivo ? 'OBSERVADO' : 'PENDIENTE', motivo, nombreRevisor: null, fechaRevision: null });
    const { fixture, el } = await crear([documento({ numeroVersion: 2 })]);
    servicio['listarPorPostulacion'] = vi.fn(() => of([{ id: 6, versiones: [version(1, 'De otro documento')] }, { id: 7, versiones: [version(1, 'Falta el sello'), version(2, null)] }]));
    const titulo = el.querySelector('button[aria-expanded]') as HTMLButtonElement;
    expect(el.textContent).toContain('Versión 2');

    titulo.click();
    fixture.detectChanges();
    expect(servicio['listarPorPostulacion']).toHaveBeenCalledWith(5);
    expect(titulo.getAttribute('aria-expanded')).toBe('true');
    expect(el.textContent).toContain('Falta el sello');
    expect(el.textContent).not.toContain('De otro documento');
    (el.querySelector('button[aria-label="Ver versión 1"]') as HTMLButtonElement).click();
    expect(servicio['obtenerArchivo']).toHaveBeenCalledWith(7, 'CONSULTA', 1);

    titulo.click();
    fixture.detectChanges();
    expect(el.textContent).not.toContain('Falta el sello');
    abrir.mockRestore();
  });

  it('muestra el motivo si el servidor rechaza la búsqueda', async () => {
    const { fixture, el, pulsar } = await crear([documento()]);
    servicio['buscar'].mockReturnValueOnce(throwError(() => ({ mensaje: 'La fecha inicial no puede ser posterior a la final' })));
    pulsar('Buscar');
    fixture.detectChanges();
    expect(el.textContent).toContain('posterior a la final');
  });
});
