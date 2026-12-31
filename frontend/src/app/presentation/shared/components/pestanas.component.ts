import { Component, Signal, computed, inject, input } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';

export interface Pestana { id: string; titulo: string; }

/** La pestaña abierta va en la dirección (?ver=...), así se conserva al recargar o compartir el enlace. */
export function pestanaActiva(pestanas: Signal<Pestana[]>): Signal<string> {
  const ruta = inject(ActivatedRoute);
  const parametros = toSignal(ruta.queryParamMap, { initialValue: ruta.snapshot.queryParamMap });
  return computed(() => {
    const pedida = parametros().get('ver');
    return (pestanas().find(p => p.id === pedida) ?? pestanas()[0]).id;
  });
}

// replaceUrl: "Volver" sale de la página en vez de recorrer las pestañas ya vistas.
@Component({
  selector: 'app-pestanas',
  imports: [RouterLink],
  template: `
  <nav aria-label="Secciones de la ficha" class="flex flex-wrap gap-x-1 border-b border-outline-variant px-3 sm:px-4">
    @for (p of pestanas(); track p.id) {
      <a [routerLink]="[]" [queryParams]="{ ver: p.id }" [replaceUrl]="true" [attr.aria-current]="p.id === activa() ? 'page' : null"
        class="px-3 py-2.5 sm:py-3.5 border-b-2 font-semibold transition-colors"
        [class]="p.id === activa() ? 'border-primary text-primary' : 'border-transparent text-on-surface-variant hover:text-primary'">
        {{ p.titulo }}
      </a>
    }
  </nav>
  `,
})
export class PestanasComponent {
  pestanas = input.required<Pestana[]>();
  activa = input.required<string>();
}
