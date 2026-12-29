import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { SeguimientoModulosComponent } from './seguimiento-modulos';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { AvanceModuloResponse, SeguimientoResponse } from '../../../domain/models/seguimiento.model';

const vacio: AvanceModuloResponse = { idModulo: 2, nombre: 'Lenguas', estado: 'SIN_INFORMACION', nota: null, evidencia: null, responsable: null, fecha: null };
const aprobado: AvanceModuloResponse = {
  idModulo: 1, nombre: 'Fundamentos', estado: 'APROBADO', nota: 85, evidencia: 'Acta 12', responsable: 'Ana Quispe', fecha: '2026-12-20T09:05:00',
};
const inicial: SeguimientoResponse = {
  resumen: { total: 2, aprobados: 1, reprobados: 0, enCurso: 0, sinInformacion: 1, porcentaje: 50 }, modulos: [aprobado, vacio],
};

describe('SeguimientoModulosComponent', () => {
  let fixture: ComponentFixture<SeguimientoModulosComponent>;
  let registrar: ReturnType<typeof vi.fn>;

  function abrir(puedeEditar = true, obtener: unknown = of(inicial)): string {
    registrar = vi.fn(() => of(inicial));
    TestBed.configureTestingModule({
      imports: [SeguimientoModulosComponent],
      providers: [{ provide: SeguimientoService, useValue: { obtener: () => obtener, registrar } }],
    });
    fixture = TestBed.createComponent(SeguimientoModulosComponent);
    fixture.componentRef.setInput('idPostulacion', 7);
    fixture.componentRef.setInput('puedeEditar', puedeEditar);
    fixture.detectChanges();
    return fixture.nativeElement.textContent;
  }

  it('muestra el porcentaje, los datos de cada módulo y avisa lo que falta sin llamarlo reprobado', () => {
    const texto = abrir();
    for (const dato of ['50 %', 'Fundamentos', 'Nota: 85', 'Acta 12', 'Ana Quispe', '20/12/2026 09:05', 'Sin información', 'Falta registrar 1 módulo', 'Reprobados: 0']) {
      expect(texto).toContain(dato);
    }
  });

  it('sin permiso solo se puede leer', () => {
    expect(abrir(false)).not.toContain('Registrar');
  });

  it('exige nota o evidencia para aprobar, y valida la nota', () => {
    abrir();
    const c = fixture.componentInstance;
    c.editar(vacio);
    c.form = { estado: 'APROBADO', nota: null, evidencia: ' ' };
    c.guardar(vacio);
    expect(c.aviso()).toContain('nota o una evidencia');
    c.form = { estado: 'APROBADO', nota: 101, evidencia: null };
    c.guardar(vacio);
    expect(c.aviso()).toContain('0 y 100');
    expect(registrar).not.toHaveBeenCalled();
  });

  it('guarda, y al volver a sin información no envía nota ni evidencia', () => {
    abrir();
    const c = fixture.componentInstance;
    let avisos = 0;
    c.registrado.subscribe(() => avisos++);
    c.editar(aprobado);
    c.guardar(aprobado);
    expect(avisos).toBe(1);
    expect(registrar).toHaveBeenLastCalledWith(7, 1, { estado: 'APROBADO', nota: 85, evidencia: 'Acta 12' });
    expect(c.editando()).toBeNull();
    c.editar(aprobado);
    c.form.estado = 'SIN_INFORMACION';
    c.guardar(aprobado);
    expect(registrar).toHaveBeenLastCalledWith(7, 1, { estado: 'SIN_INFORMACION', nota: null, evidencia: null });
  });

  it('un programa sin módulos no muestra 0 %, y un error de carga se avisa', () => {
    const sinModulos = { resumen: { total: 0, aprobados: 0, reprobados: 0, enCurso: 0, sinInformacion: 0, porcentaje: null }, modulos: [] };
    const texto = abrir(true, of(sinModulos));
    expect(texto).toContain('no tiene módulos');
    expect(texto).not.toContain('%');
    TestBed.resetTestingModule();
    expect(abrir(true, throwError(() => new Error('sin conexión')))).toContain('No se pudo cargar');
  });
});
