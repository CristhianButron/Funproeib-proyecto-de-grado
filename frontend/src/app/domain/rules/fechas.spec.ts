import { hoy, programaFinalizo } from './fechas';

describe('reglas de fechas', () => {
  it('a las 21:00 de Bolivia sigue siendo hoy, aunque en UTC ya sea mañana', () => {
    expect(hoy(new Date('2026-07-01T01:00:00Z'))).toBe('2026-06-30');
    expect(hoy(new Date('2026-07-01T04:00:00Z'))).toBe('2026-07-01');
  });

  it('un programa finaliza el mismo día de su fecha de fin', () => {
    expect(programaFinalizo({ fechaFin: '2026-06-30' }, '2026-06-29')).toBe(false);
    expect(programaFinalizo({ fechaFin: '2026-06-30' }, '2026-06-30')).toBe(true);
    expect(programaFinalizo(null)).toBe(false);
  });
});
