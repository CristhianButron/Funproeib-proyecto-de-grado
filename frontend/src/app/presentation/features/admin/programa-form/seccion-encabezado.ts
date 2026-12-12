import { Component, input } from '@angular/core';

@Component({
  selector: 'app-seccion-encabezado',
  template: `
  <div class="flex items-center gap-3 mb-2 pb-5 border-b border-outline-variant">
    <span class="w-11 h-11 rounded-xl bg-primary-fixed text-primary flex items-center justify-center shrink-0"><span class="material-symbols-outlined">{{ icono() }}</span></span>
    <div>
      <h2 class="font-bold text-on-surface text-lg">{{ titulo() }}</h2>
      <p class="text-xs text-on-surface-variant"><ng-content /></p>
    </div>
  </div>
  `,
})
export class SeccionEncabezadoComponent {
  icono = input.required<string>();
  titulo = input.required<string>();
}
