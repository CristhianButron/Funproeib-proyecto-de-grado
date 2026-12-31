import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { FichaPostulacionComponent } from './ficha-postulacion';
import { AuthService } from '../../../application/services/auth.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { UsuarioService } from '../../../application/services/usuario.service';

describe('FichaPostulacionComponent', () => {
  async function abrir(url: string, estado: string) {
    const po = { id: 7, idUsuario: 3, idPrograma: 2, nombrePrograma: 'Taller', fechaPostulacion: '2026-12-01', estado, estadoAprovechamiento: 'PENDIENTE', decisionesPosibles: estado === 'EVALUADA' ? ['ACEPTADA', 'RECHAZADA'] : [] };
    const cambiarEstado = vi.fn((_id: number, nuevo: string) => of({ ...po, estado: nuevo, decisionesPosibles: [] }));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([{ path: 'admin/postulaciones/:id', component: FichaPostulacionComponent }]),
        { provide: PostulacionService, useValue: { obtenerPorId: () => of(po), listarHistorial: () => of([]), cambiarEstado } },
        { provide: DocumentoService, useValue: { listarPorPostulacion: () => of([]) } },
        { provide: UsuarioService, useValue: { obtenerPorId: () => of({ nombreCompleto: 'Ana Quispe', correo: 'ana@ejemplo.test', carreras: [] }) } },
        { provide: ProgramaService, useValue: { obtenerPorId: () => of({ fechaFin: '2025-01-01' }) } },
        { provide: AuthService, useValue: { tienePermiso: () => true } },
      ],
    });
    const harness = await RouterTestingHarness.create(url);
    const el = harness.routeNativeElement!;
    return { harness, el, cambiarEstado, pestanas: () => [...el.querySelectorAll('nav[aria-label="Secciones de la ficha"] a')] as HTMLAnchorElement[] };
  }

  it('abre en Estado y muestra una sola sección a la vez', async () => {
    const { harness, el, pestanas } = await abrir('/admin/postulaciones/7', 'EVALUADA');
    expect(el.textContent).toContain('Estado actual');
    expect(el.textContent).not.toContain('ana@ejemplo.test');

    pestanas()[2].click();
    await harness.fixture.whenStable();
    harness.detectChanges();
    expect(TestBed.inject(Router).url).toBe('/admin/postulaciones/7?ver=datos');
    expect(el.textContent).toContain('ana@ejemplo.test');
    expect(el.textContent).not.toContain('Estado actual');
  });

  it('el resultado final aparece solo si fue aceptada; una pestaña desconocida abre la primera', async () => {
    const evaluada = await abrir('/admin/postulaciones/7?ver=resultado', 'EVALUADA');
    expect(evaluada.pestanas()).toHaveLength(3);
    expect(evaluada.el.textContent).toContain('Estado actual');
    TestBed.resetTestingModule();
    const aceptada = await abrir('/admin/postulaciones/7?ver=resultado', 'ACEPTADA');
    expect(aceptada.pestanas()).toHaveLength(4);
    expect(aceptada.el.textContent).toContain('Resultado actual');
  });

  it('cambia el estado con su motivo', async () => {
    const { harness, el, cambiarEstado } = await abrir('/admin/postulaciones/7', 'EVALUADA');
    harness.routeDebugElement!.componentInstance.motivo = ' Cumple ';
    [...el.querySelectorAll('button')].find(b => b.textContent === 'Aceptada')!.click();
    expect(cambiarEstado).toHaveBeenCalledWith(7, 'ACEPTADA', 'Cumple');
  });
});
