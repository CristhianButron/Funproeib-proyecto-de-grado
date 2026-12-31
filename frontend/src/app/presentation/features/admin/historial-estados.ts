import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { Component, Input, OnChanges, computed, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { CambioEstadoResponse, EstadoPostulacion } from '../../../domain/models/postulacion.model';
import { LegiblePipe } from '../../shared/pipes/texto.pipes';
import { badgePostulacion } from '../../shared/utils/estado-colores';

// Quién cambió cada estado, cuándo y por qué. Muestra el último cambio; los anteriores se despliegan.
@Component({
  selector: 'app-historial-estados',
  imports: [DatePipe, NgTemplateOutlet, LegiblePipe],
  template: `
    @if (cargando()) {
      <p class="text-sm text-on-surface-variant">Cargando historial...</p>
    } @else if (error()) {
      <p class="text-sm text-error">No se pudo cargar el historial de estados.</p>
    } @else {
      @if (ultimo(); as c) {
        <ng-container [ngTemplateOutlet]="cambio" [ngTemplateOutletContext]="{ $implicit: c }" />
      }
      @if (anteriores().length > 0) {
        <button type="button" (click)="abierto.set(!abierto())" [attr.aria-expanded]="abierto()" class="mt-3 font-semibold text-primary hover:underline flex items-center gap-1">
          <span class="material-symbols-outlined text-[20px]" aria-hidden="true">{{ abierto() ? 'expand_less' : 'expand_more' }}</span>
          {{ abierto() ? 'Ocultar cambios anteriores' : 'Ver cambios anteriores (' + anteriores().length + ')' }}
        </button>
      }
      @if (abierto()) {
        <ol class="mt-3 space-y-3">
          @for (c of anteriores(); track $index) { <li><ng-container [ngTemplateOutlet]="cambio" [ngTemplateOutletContext]="{ $implicit: c }" /></li> }
        </ol>
      }
      @if (incompleto() && (abierto() || anteriores().length === 0)) {
        <p class="mt-3 text-sm text-on-surface-variant">Esta postulación es anterior al registro del historial: los cambios previos no quedaron guardados.</p>
      }
    }

    <ng-template #cambio let-c>
      <div class="bg-surface-low rounded-lg px-4 py-3">
        <div class="flex flex-wrap items-center gap-2">
          @if (c.estadoAnterior) {
            <span class="px-2.5 py-1 etiqueta" [class]="badge(c.estadoAnterior)">{{ c.estadoAnterior | legible }}</span>
            <span class="material-symbols-outlined text-[18px] text-on-surface-variant" aria-label="pasó a">arrow_forward</span>
          }
          <span class="px-2.5 py-1 etiqueta" [class]="badge(c.estadoNuevo)">{{ c.estadoNuevo | legible }}</span>
        </div>
        <p class="text-sm text-on-surface-variant mt-2">{{ c.fecha | date:'dd/MM/yyyy HH:mm' }} · {{ c.nombreUsuario || 'Sistema' }}</p>
        @if (c.motivo) { <p class="mt-1 break-words">{{ c.motivo }}</p> }
      </div>
    </ng-template>
  `,
})
export class HistorialEstadosComponent implements OnChanges {
  @Input({ required: true }) idPostulacion!: number;
  // No se muestra: al cambiar, indica que hay una fila nueva y se vuelve a pedir el historial.
  @Input() estadoActual?: EstadoPostulacion;

  cambios = signal<CambioEstadoResponse[]>([]);
  cargando = signal(true);
  error = signal(false);
  abierto = signal(false);
  ultimo = computed(() => this.cambios().at(-1));
  /** Del más reciente al más antiguo. */
  anteriores = computed(() => this.cambios().slice(0, -1).reverse());
  // Un historial completo siempre empieza con la creación, que no tiene estado anterior.
  incompleto = computed(() => this.cambios()[0]?.estadoAnterior !== null);

  badge = badgePostulacion;
  private pedido?: Subscription;

  constructor(private postulacionService: PostulacionService) {}

  ngOnChanges(): void {
    this.pedido?.unsubscribe();
    this.error.set(false);
    this.pedido = this.postulacionService.listarHistorial(this.idPostulacion).subscribe({
      next: (cambios) => { this.cambios.set(cambios); this.cargando.set(false); },
      error: () => { this.error.set(true); this.cargando.set(false); },
    });
  }
}
