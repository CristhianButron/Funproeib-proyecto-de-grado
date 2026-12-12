// Regla de dependencia de la arquitectura cebolla: cada anillo solo puede importar anillos más internos.
//   domain  <-  application  <-  infrastructure / presentation   (app.config.ts y app.routes.ts los ensamblan)
// Uso: npm run arch
import { readdirSync, readFileSync } from 'node:fs';
import { dirname, join, relative, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const APP = resolve(dirname(fileURLToPath(import.meta.url)), '../src/app');
const PERMITIDO = {
  domain: ['domain'],
  application: ['domain', 'application'],
  infrastructure: ['domain', 'application', 'infrastructure'],
  presentation: ['domain', 'application', 'presentation'],
};
// Los anillos internos tampoco conocen detalles técnicos: ni HTTP, ni router, ni almacenamiento del navegador.
const PROHIBIDO = {
  domain: /@angular\/|\b(localStorage|sessionStorage|fetch)\b/,
  application: /@angular\/(?!core')|\b(localStorage|sessionStorage|fetch)\b/,
  // Los errores llegan ya traducidos (ErrorApi): leer err.error o err.status sería volver a depender de HTTP.
  presentation: /@angular\/common\/http|\berr\??\.(error|status)\b/,
};

const errores = [];
let revisados = 0;
for (const [capa, permitidas] of Object.entries(PERMITIDO)) {
  for (const nombre of readdirSync(join(APP, capa), { recursive: true })) {
    if (!nombre.endsWith('.ts') || nombre.endsWith('.spec.ts')) continue;
    revisados++;
    const archivo = join(APP, capa, nombre);
    const codigo = readFileSync(archivo, 'utf8').replace(/\/\*[\s\S]*?\*\/|^\s*\/\/.*$/gm, '');
    for (const [, destino] of codigo.matchAll(/(?:from|import)\s*\(?\s*'(\.[^']+)'/g)) {
      const capaDestino = relative(APP, resolve(dirname(archivo), destino)).split(sep)[0];
      const esEntorno = capa === 'infrastructure' && destino.includes('environments/');
      if (!permitidas.includes(capaDestino) && !esEntorno) errores.push(`${capa}/${nombre} importa ${destino}`);
    }
    const detalle = PROHIBIDO[capa]?.exec(codigo);
    if (detalle) errores.push(`${capa}/${nombre} usa un detalle técnico: ${detalle[0]}`);
  }
}

if (errores.length) {
  console.error('Dependencias que rompen la arquitectura:\n- ' + errores.join('\n- '));
  process.exit(1);
}
console.log(`Arquitectura correcta: ${revisados} archivos revisados.`);
