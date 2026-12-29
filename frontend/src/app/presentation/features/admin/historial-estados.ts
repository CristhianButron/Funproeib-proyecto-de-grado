import { DatePipe } from '@angular/common';
import { Component, Input, OnChanges, computed, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { CambioEstadoResponse, EstadoPostulacion } from '../../../domain/models/postulacion.model';
import { badgePostulacion } from '../../shared/utils/estado-colores';

// Recorrido de una postulación: quién cambió cada estado, cuándo y por qué. Solo lectura.
@Component({
  selector: 'app-historial-estados',
  imports: [DatePipe],
  template: `
    @if (cargando()) {
      <p class="text-sm text-on-surface-variant">Cargando historial...</p>
    } @else if (error()) {
      <p class="text-sm text-error">No se pudo cargar el historial de estados.</p>
    } @else {
      @if (incompleto()) {
        <p class="mb-4 p-3 rounded-lg bg-amber-100 text-amber-800 text-sm">
          Esta postulación es anterior al registro del historial: los cambios previos no quedaron guardados.
        </p>
      }
      <ol class="space-y-3">
        @for (c of cambios(); track $index) {
          <li class="bg-surface-low rounded-lg px-4 py-3">
            <div class="flex flex-wrap items-center gap-2">
              @if (c.estadoAnterior) {
                <span class="px-2.5 py-1 rounded-full text-xs font-bold" [class]="badge(c.estadoAnterior)">{{ c.estadoAnterior }}</span>
                <span class="material-symbols-outlined text-[18px] text-on-surface-variant" aria-label="pasó a">arrow_forward</span>
              }
              <span class="px-2.5 py-1 rounded-full text-xs font-bold" [class]="badge(c.estadoNuevo)">{{ c.estadoNuevo }}</span>
            </div>
            <p class="text-xs text-on-surface-variant mt-2">{{ c.fecha | date:'dd/MM/yyyy HH:mm' }} · {{ c.nombreUsuario || 'Sistema' }}</p>
            @if (c.motivo) { <p class="text-sm mt-1 break-words">{{ c.motivo }}</p> }
          </li>
        }
      </ol>
    }
  `,
})
export class HistorialEstadosComponent implements OnChanges {
  @Input({ required: true }) idPostulacion!: number;
  // No se muestra: al cambiar, indica que hay una fila nueva y se vuelve a pedir el historial.
  @Input() estadoActual?: EstadoPostulacion;

  cambios = signal<CambioEstadoResponse[]>([]);
  cargando = signal(true);
  error = signal(false);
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
