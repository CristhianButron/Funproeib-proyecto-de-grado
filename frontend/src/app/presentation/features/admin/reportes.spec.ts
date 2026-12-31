import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ReportesComponent } from './reportes';
import { ProgramaService } from '../../../application/services/programa.service';
import { ReporteService } from '../../../application/services/reporte.service';
import { UbicacionService } from '../../../application/services/ubicacion.service';
import { OpcionesReporte, ReporteGuardado, TablaReporte } from '../../../domain/models/reporte.model';

const op = (clave: string, titulo: string, personal = false) => ({ clave, titulo, personal });
const opciones: OpcionesReporte = {
  columnas: [op('NOMBRE', 'Nombre completo'), op('CI', 'CI', true), op('GENERO', 'Género')],
  agrupaciones: [op('PROGRAMA', 'Programa'), op('CIUDAD', 'Ciudad'), op('RESULTADO', 'Resultado final')],
  indicadores: [op('CANTIDAD', 'Beneficiarios'), op('PORCENTAJE', '% del total')],
};
const tabla: TablaReporte = {
  columnas: [{ clave: 'PROGRAMA', titulo: 'Programa', tipo: 'TEXTO' }, { clave: 'CANTIDAD', titulo: 'Beneficiarios', tipo: 'ENTERO' }],
  filas: [['Curso EIB', 3]], totales: ['Total', 3], total: 3,
};
const ajeno: ReporteGuardado = {
  id: 5, nombre: 'Del equipo', compartido: true, autor: 'Ana', puedeModificarse: false, actualizado: '2026-12-31T10:00:00',
  configuracion: { filtro: { genero: 'FEMENINO' }, columnas: [], agrupaciones: ['CIUDAD', 'RESULTADO'], indicadores: ['CANTIDAD'] },
};

describe('ReportesComponent', () => {
  let servicio: Record<string, ReturnType<typeof vi.fn>>;

  function abrir(generar: unknown = of(tabla)) {
    servicio = {
      opciones: vi.fn(() => of(opciones)), generar: vi.fn(() => generar), listarGuardados: vi.fn(() => of([ajeno])),
      guardar: vi.fn(r => of({ ...ajeno, ...r, id: 6, puedeModificarse: true })), actualizar: vi.fn((id, r) => of({ ...ajeno, ...r, id, puedeModificarse: true })),
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: ReporteService, useValue: servicio },
        { provide: ProgramaService, useValue: { listarTodos: () => of([]) } },
        { provide: UbicacionService, useValue: { listarPaises: () => of([]), listarCiudades: () => of([]) } },
      ],
    });
    const fixture = TestBed.createComponent(ReportesComponent);
    fixture.detectChanges();
    return { fixture, c: fixture.componentInstance, texto: () => { fixture.detectChanges(); return fixture.nativeElement.textContent as string; } };
  }

  it('un modelo muestra enseguida la tabla con su total', () => {
    const { c, texto } = abrir();
    c.usarModelo(c.MODELOS[0]);
    expect(servicio['generar']).toHaveBeenCalledWith({ filtro: {}, columnas: [], agrupaciones: ['PROGRAMA'], indicadores: ['CANTIDAD', 'PORCENTAJE'] });
    for (const dato of ['3 beneficiarios', 'Curso EIB', 'Total', 'Todos los programas finalizados']) expect(texto()).toContain(dato);
  });

  it('desde cero no pide nada al servidor hasta que se elige qué mostrar', () => {
    const { c, texto } = abrir();
    c.desdeCero();
    c.ir('resultado');
    expect(servicio['generar']).not.toHaveBeenCalled();
    expect(texto()).toContain('por cuál dato agrupar');
    c.agrupar(0, 'CIUDAD');
    c.agrupar(1, 'RESULTADO');
    c.agrupar(0, 'RESULTADO');
    expect(c.config().agrupaciones).toEqual(['RESULTADO']);
    c.ir('resultado');
    expect(servicio['generar']).toHaveBeenCalledTimes(1);
  });

  it('una lista envía solo sus columnas, en orden, y advierte si hay datos personales', () => {
    const { c, texto } = abrir(of({ columnas: [{ clave: 'CI', titulo: 'CI', tipo: 'TEXTO' }], filas: [['123']], totales: null, total: 1 }));
    c.desdeCero();
    c.agrupar(0, 'CIUDAD');
    c.esResumen.set(false);
    c.config.update(x => ({ ...x, columnas: [] }));
    c.alternar('columnas', 'CI');
    c.alternar('columnas', 'NOMBRE');
    c.ir('resultado');
    expect(servicio['generar']).toHaveBeenCalledWith({ filtro: {}, columnas: ['NOMBRE', 'CI'], agrupaciones: [], indicadores: [] });
    expect(texto()).toContain('Incluye datos personales (CI)');
  });

  it('cambiar uno compartido por otra persona guarda una copia propia; después se actualiza esa copia', () => {
    const { c } = abrir();
    c.abrir(ajeno);
    expect(c.textoFiltros()).toBe('Femenino');
    c.guardar(false);
    expect(servicio['guardar']).toHaveBeenCalledTimes(1);
    c.nombreNuevo.set('Otro nombre');
    c.guardar(false);
    expect(servicio['actualizar']).toHaveBeenCalledWith(6, expect.objectContaining({ nombre: 'Otro nombre' }));
  });

  it('muestra el motivo si el servidor lo rechaza', () => {
    const { c, texto } = abrir(throwError(() => ({ mensaje: 'No tienes permiso para verlo' })));
    c.usarModelo(c.MODELOS[0]);
    expect(texto()).toContain('No tienes permiso para verlo');
  });
});
