import { avisoDeCalidad, medirNitidez, revisarFoto } from './calidad-foto';

const LADO = 60;
const imagen = (valor: (x: number, y: number) => number) =>
  Float32Array.from({ length: LADO * LADO }, (_, i) => valor(i % LADO, Math.floor(i / LADO)));

describe('calidad de la foto del carnet', () => {
  const nitida = imagen(x => (x % 6 < 3 ? 20 : 220));
  const borrosa = imagen(x => 120 + 100 * Math.sin(x / 15));

  it('distingue bordes marcados de transiciones suaves', () => {
    expect(avisoDeCalidad(1600, 1000, medirNitidez(nitida, LADO, LADO))).toBeNull();
    expect(avisoDeCalidad(1600, 1000, medirNitidez(borrosa, LADO, LADO))).toContain('borrosa');
  });

  it('una foto oscura o lavada pero nítida no se confunde con una borrosa', () => {
    expect(avisoDeCalidad(1600, 1000, medirNitidez(nitida.map(v => v * 0.2), LADO, LADO))).toBeNull();
  });

  it('avisa si es muy pequeña, sin importar si es vertical', () => {
    expect(avisoDeCalidad(640, 480, 1)).toContain('muy pequeña (640 × 480');
    expect(avisoDeCalidad(480, 640, 1)).toContain('muy pequeña');
    expect(avisoDeCalidad(600, 800, 1)).toBeNull();
  });

  it('si no se puede analizar, no avisa ni falla', async () => {
    expect(await revisarFoto(new File(['x'], 'a.jpg'))).toBeNull();
  });
});
