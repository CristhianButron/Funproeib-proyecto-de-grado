import { Component, computed, input } from '@angular/core';
import { EstadoModulo, MiPrograma } from '../../../domain/models/seguimiento.model';
import { hoy } from '../../../domain/rules/fechas';
import { FechaPipe, LegiblePipe } from '../../shared/pipes/texto.pipes';
import { badgeModulo } from '../../shared/utils/estado-colores';

const LABEL_MODULO: Record<EstadoModulo, string> = {
  SIN_INFORMACION: 'Sin registrar', EN_CURSO: 'En curso', APROBADO: 'Aprobado', REPROBADO: 'Reprobado',
};

/** Un programa de la persona: si aprobó y cómo va en cada módulo. No muestra notas. */
@Component({
  selector: 'app-mi-programa',
  imports: [FechaPipe, LegiblePipe],
  template: `
    @let p = programa();
    <div class="flex items-start justify-between gap-3 flex-wrap">
      <div class="min-w-0">
        <h3 class="font-titulo text-xl font-semibold break-words">{{ p.nombrePrograma }}</h3>
        <p class="text-on-surface-variant">{{ p.tipo | legible }}{{ p.edicion ? ' · Edición ' + p.edicion : '' }} · {{ p.fechaInicio | fecha }} al {{ p.fechaFin | fecha }}</p>
      </div>
      <p class="px-3 py-1 rounded font-semibold" [class]="situacion().clase">{{ situacion().texto }}</p>
    </div>
    @if (p.avance.porcentaje !== null) {
      <div class="mt-4 flex items-center gap-3">
        <div class="flex-1 h-2 rounded-full bg-surface-high overflow-hidden" role="progressbar" [attr.aria-label]="'Módulos aprobados de ' + p.nombrePrograma"
          aria-valuemin="0" aria-valuemax="100" [attr.aria-valuenow]="p.avance.porcentaje"><div class="h-full bg-secondary" [style.width.%]="p.avance.porcentaje"></div></div>
        <span class="text-sm text-on-surface-variant">{{ p.avance.aprobados }} de {{ p.avance.total }} módulos aprobados</span>
      </div>
      <details class="mt-3">
        <summary class="cursor-pointer font-semibold text-primary">Ver módulos</summary>
        <ol class="mt-2 divide-y divide-outline-variant">
          @for (m of p.modulos; track $index) {
            <li class="py-2 flex items-center justify-between gap-3"><span class="min-w-0 break-words">{{ $index + 1 }}. {{ m.nombre }}</span>
              <span class="px-2 py-0.5 etiqueta shrink-0" [class]="badge(m.estado)">{{ LABEL[m.estado] }}</span></li>
          }
        </ol>
      </details>
    }
  `,
})
export class MiProgramaComponent {
  programa = input.required<MiPrograma>();
  LABEL = LABEL_MODULO;
  badge = badgeModulo;

  situacion = computed(() => {
    const p = this.programa();
    if (p.resultado === 'APROBADO') return { texto: 'Aprobaste', clase: 'bg-secondary-light text-on-secondary-container' };
    if (p.resultado === 'REPROBADO') return { texto: 'No aprobaste', clase: 'bg-error-container text-on-error-container' };
    if (p.resultado === 'ABANDONO') return { texto: 'Registrado como abandono', clase: 'bg-surface-high text-on-surface-variant' };
    if (p.finalizado) return { texto: 'Terminó. Tu resultado aún no se registró', clase: 'bg-amber-100 text-amber-800' };
    return p.fechaInicio > hoy() ? { texto: 'Aún no empieza', clase: 'bg-primary-fixed text-primary' } : { texto: 'En curso', clase: 'bg-primary-fixed text-primary' };
  });
}
