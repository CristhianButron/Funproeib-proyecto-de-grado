import { FechaPipe, LegiblePipe } from './texto.pipes';

describe('textos legibles', () => {
  it('convierte valores del servidor en texto normal', () => {
    const p = new LegiblePipe();
    expect(p.transform('PREFIERO_NO_INDICAR')).toBe('Prefiero no indicar');
    expect(p.transform('TECNICO_SUPERIOR')).toBe('Técnico superior');
    expect(p.transform(null)).toBe('');
  });

  it('muestra las fechas en día/mes/año, con o sin hora', () => {
    const p = new FechaPipe();
    expect(p.transform('2027-01-07')).toBe('07/01/2027');
    expect(p.transform('2027-01-07T10:30:00')).toBe('07/01/2027');
    expect(p.transform(undefined)).toBe('');
  });
});
