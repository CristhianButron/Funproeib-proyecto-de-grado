import { Component, input } from '@angular/core';

@Component({
  selector: 'app-seccion-encabezado',
  template: `
    <h2 class="text-2xl font-semibold text-on-surface">{{ titulo() }}</h2>
    <p class="mt-1.5 text-on-surface-variant max-w-prose leading-relaxed"><ng-content /></p>
  `,
})
export class SeccionEncabezadoComponent {
  titulo = input.required<string>();
}
