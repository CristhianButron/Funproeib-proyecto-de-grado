import { Component, Input, OnChanges, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { EstadoAprovechamiento } from '../../../domain/models/postulacion.model';
import { ParticipacionResponse } from '../../../domain/models/seguimiento.model';
import { badgeAprovechamiento } from '../../shared/utils/estado-colores';
import { FechaPipe, LegiblePipe } from '../../shared/pipes/texto.pipes';

const LABEL: Record<EstadoAprovechamiento, string> = {
  PENDIENTE: 'Pendiente', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', ABANDONO: 'Abandono',
};

/** Todos los programas en los que la persona fue aceptada. */
@Component({
  selector: 'app-trayectoria',
  imports: [FechaPipe, LegiblePipe, RouterLink],
  template: `
    @if (error()) {
      <p class="text-sm text-error">No se pudo cargar el historial de programas.</p>
    } @else {
      <ul class="space-y-2">
        @for (p of programas(); track p.idPostulacion) {
          <li class="flex items-center justify-between gap-3 flex-wrap bg-surface-low rounded-lg px-4 py-3">
            <div class="min-w-0">
              <p class="font-semibold text-sm break-words">
                {{ p.nombrePrograma }}{{ p.edicion ? ' · Edición ' + p.edicion : '' }}
                @if (p.idPostulacion === idPostulacion) { <span class="text-xs font-normal text-on-surface-variant">(esta ficha)</span> }
              </p>
              <p class="text-xs text-on-surface-variant">
                {{ p.tipo | legible }} · {{ p.fechaInicio | fecha }} → {{ p.fechaFin | fecha }} ·
                {{ p.resumen.porcentaje === null ? 'sin módulos' : 'avance ' + p.resumen.porcentaje + ' %' }}
              </p>
            </div>
            <div class="flex items-center gap-3">
              <span class="px-3 py-1 etiqueta" [class]="badge(p.estadoAprovechamiento)">{{ LABEL[p.estadoAprovechamiento] }}</span>
              @if (p.idPostulacion !== idPostulacion) {
                <a [routerLink]="['../../beneficiarios', p.idPostulacion]" class="text-xs font-semibold text-primary hover:underline">Ver ficha</a>
              }
            </div>
          </li>
        }
      </ul>
    }
  `,
})
export class TrayectoriaComponent implements OnChanges {
  @Input({ required: true }) idUsuario!: number;
  /** La ficha abierta, para señalarla en la lista. */
  @Input() idPostulacion?: number;

  LABEL = LABEL;
  badge = badgeAprovechamiento;
  programas = signal<ParticipacionResponse[]>([]);
  error = signal(false);
  private pedido?: Subscription;

  constructor(private seguimientoService: SeguimientoService) {}

  ngOnChanges(): void {
    this.cargar();
  }

  cargar(): void {
    this.pedido?.unsubscribe();
    this.error.set(false);
    this.pedido = this.seguimientoService.listarPorUsuario(this.idUsuario).subscribe({
      next: (p) => this.programas.set(p),
      error: () => this.error.set(true),
    });
  }
}
