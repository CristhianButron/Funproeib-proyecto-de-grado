import type { Borders, CellValue, Fill, Workbook } from 'exceljs';
import { TablaReporte, TipoCelda, ValorCelda } from '../../../domain/models/reporte.model';
import { descargarBlob } from './descargar-archivo';

const TINTA = 'FF4B1A22';
const FORMATO: Partial<Record<TipoCelda, string>> = { ENTERO: '#,##0', DECIMAL: '0.00', PORCENTAJE: '0.0%', FECHA: 'dd/mm/yyyy' };
const LINEA: Partial<Borders> = { bottom: { style: 'thin', color: { argb: 'FFD8DADE' } } };

/** Texto de una celda en pantalla; el Excel lleva el mismo valor, pero como número o fecha de verdad. */
export function textoCelda(valor: ValorCelda, tipo: TipoCelda): string {
  if (valor === null) return '—';
  if (tipo === 'FECHA') return String(valor).split('-').reverse().join('/');
  if (tipo === 'PORCENTAJE') return `${Number(valor).toFixed(1)} %`;
  return tipo === 'DECIMAL' ? Number(valor).toFixed(2) : String(valor);
}

function valorExcel(valor: ValorCelda, tipo: TipoCelda): CellValue {
  if (valor === null) return null;
  if (tipo === 'FECHA') return new Date(`${valor}T00:00:00Z`);
  return tipo === 'PORCENTAJE' ? Number(valor) / 100 : valor;
}

/** Agrega al libro una hoja con exactamente la tabla que se ve en pantalla. */
export function agregarHoja(libro: Workbook, titulo: string, descripcion: string, tabla: TablaReporte): void {
  const hoja = libro.addWorksheet('Reporte', { views: [{ state: 'frozen', ySplit: 4 }], pageSetup: { orientation: 'landscape', fitToPage: true, fitToHeight: 0 } });
  const fondo: Fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: TINTA } };

  hoja.getCell(1, 1).value = titulo;
  hoja.getCell(1, 1).font = { bold: true, size: 14, color: { argb: TINTA } };
  hoja.getCell(2, 1).value = descripcion;
  hoja.getCell(2, 1).font = { color: { argb: 'FF43454F' } };

  const encabezado = hoja.getRow(4);
  tabla.columnas.forEach((c, i) => {
    const celda = encabezado.getCell(i + 1);
    celda.value = c.titulo;
    celda.font = { bold: true, color: { argb: 'FFFFFFFF' } };
    celda.fill = fondo;
    const largo = Math.max(c.titulo.length, ...tabla.filas.map(f => textoCelda(f[i], c.tipo).length));
    hoja.getColumn(i + 1).width = Math.min(Math.max(largo + 3, 10), 60);
  });
  hoja.autoFilter = { from: { row: 4, column: 1 }, to: { row: 4, column: tabla.columnas.length } };

  [...tabla.filas, ...(tabla.totales ? [tabla.totales] : [])].forEach((valores, n) => {
    const fila = hoja.getRow(5 + n);
    tabla.columnas.forEach((c, i) => {
      const celda = fila.getCell(i + 1);
      celda.value = valorExcel(valores[i], c.tipo);
      celda.border = LINEA;
      if (FORMATO[c.tipo]) celda.numFmt = FORMATO[c.tipo]!;
      if (n === tabla.filas.length) celda.font = { bold: true };
    });
  });
}

export async function descargarExcel(titulo: string, descripcion: string, tabla: TablaReporte, nombreArchivo: string): Promise<void> {
  // Carga diferida: exceljs pesa ~960KB y solo hace falta al exportar.
  // En el navegador se empaqueta su versión CommonJS, que llega entera en "default"; en las pruebas llega con nombres.
  const modulo: typeof import('exceljs') & { default?: typeof import('exceljs') } = await import('exceljs');
  const libro = new (modulo.default ?? modulo).Workbook();
  libro.creator = 'FUNPROEIB ANDES';
  libro.created = new Date();
  agregarHoja(libro, titulo, descripcion, tabla);
  const contenido = await libro.xlsx.writeBuffer();
  descargarBlob(new Blob([contenido], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }), nombreArchivo);
}
