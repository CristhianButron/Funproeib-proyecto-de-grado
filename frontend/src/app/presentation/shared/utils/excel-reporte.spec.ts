import { Workbook } from 'exceljs';
import { TablaReporte } from '../../../domain/models/reporte.model';
import { agregarHoja, textoCelda } from './excel-reporte';

const tabla: TablaReporte = {
  columnas: [
    { clave: 'PROGRAMA', titulo: 'Programa', tipo: 'TEXTO' }, { clave: 'CANTIDAD', titulo: 'Beneficiarios', tipo: 'ENTERO' },
    { clave: 'PORCENTAJE', titulo: '% del total', tipo: 'PORCENTAJE' }, { clave: 'FECHA_FIN', titulo: 'Finalizó', tipo: 'FECHA' },
  ],
  filas: [['Curso', 2, 66.7, '2026-06-01'], ['=1+1', 1, 33.3, null]],
  totales: ['Total', 3, 100, null],
  total: 3,
};

describe('Excel del reporte', () => {
  it('lleva las mismas filas, columnas y totales que la pantalla', () => {
    const libro = new Workbook();
    agregarHoja(libro, 'Por programa', 'Todos', tabla);
    const hoja = libro.getWorksheet('Reporte')!;
    expect([1, 2, 3, 4].map(i => hoja.getCell(4, i).value)).toEqual(tabla.columnas.map(c => c.titulo));
    expect(hoja.getCell(5, 2).value).toBe(2);
    expect(hoja.getCell(5, 3).value).toBeCloseTo(0.667);
    expect(hoja.getCell(5, 4).value).toEqual(new Date('2026-06-01T00:00:00Z'));
    expect(hoja.getCell(6, 1).value).toBe('=1+1'); // texto, no una fórmula
    expect(hoja.getCell(7, 1).value).toBe('Total');
    expect(hoja.rowCount).toBe(7);
  });

  it('muestra cada tipo de valor de forma legible', () => {
    expect(textoCelda('2026-06-01', 'FECHA')).toBe('01/06/2026');
    expect(textoCelda(66.7, 'PORCENTAJE')).toBe('66.7 %');
    expect(textoCelda(80, 'DECIMAL')).toBe('80.00');
    expect(textoCelda(null, 'DECIMAL')).toBe('—');
    expect(textoCelda(0, 'ENTERO')).toBe('0');
  });
});
