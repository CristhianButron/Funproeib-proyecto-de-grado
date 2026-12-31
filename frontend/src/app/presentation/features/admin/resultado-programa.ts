import { Component, computed, input, output, signal } from '@angular/core';
import { AuthService } from '../../../application/services/auth.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { EstadoAprovechamiento, PostulacionResponse } from '../../../domain/models/postulacion.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { programaFinalizo } from '../../../domain/rules/fechas';
import { FechaPipe } from '../../shared/pipes/texto.pipes';
import { ToastService } from '../../shared/services/toast.service';
import { badgeAprovechamiento } from '../../shared/utils/estado-colores';

const LABEL: Record<EstadoAprovechamiento, string> = {
  PENDIENTE: 'Pendiente', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', ABANDONO: 'Abandono',
};

/** Cómo terminó una persona aceptada en su programa; quien tiene permiso puede registrarlo. */
@Component({
  selector: 'app-resultado-programa',
  imports: [FechaPipe],
  template: `
    <p class="flex items-center gap-2">Resultado actual:
      <span class="px-3 py-1 etiqueta" [class]="badge(postulacion().estadoAprovechamiento)">{{ LABEL[postulacion().estadoAprovechamiento] }}</span>
    </p>
    @if (auth.tienePermiso('BENEFICIARIOS_EDITAR')) {
      <p class="mt-6 mb-3 font-semibold">Cambiar a</p>
      <div class="flex flex-wrap gap-2">
        @for (e of opciones(); track e) {
          <button type="button" (click)="registrar(e)" [disabled]="guardando() || (!finalizo() && (e === 'APROBADO' || e === 'REPROBADO'))"
            class="px-4 py-2 rounded-lg font-semibold border border-primary text-primary hover:bg-primary-fixed transition-colors disabled:opacity-40 disabled:cursor-not-allowed">{{ LABEL[e] }}</button>
        }
      </div>
      @if (!finalizo() && programa(); as p) {
        <p class="mt-3 text-on-surface-variant">Podrás marcar Aprobado o Reprobado desde el {{ p.fechaFin | fecha }}, cuando termine el programa.</p>
      }
      <p class="mt-3 text-on-surface-variant">El postulante verá este resultado en su cuenta, sin notas.</p>
    }
  `,
})
export class ResultadoProgramaComponent {
  postulacion = input.required<PostulacionResponse>();
  programa = input<ProgramaResponse | null>(null);
  actualizado = output<PostulacionResponse>();

  LABEL = LABEL;
  badge = badgeAprovechamiento;
  guardando = signal(false);
  finalizo = computed(() => programaFinalizo(this.programa()));
  opciones = computed(() => (['APROBADO', 'REPROBADO', 'ABANDONO', 'PENDIENTE'] as const).filter(e => e !== this.postulacion().estadoAprovechamiento));

  constructor(private postulacionService: PostulacionService, private toast: ToastService, public auth: AuthService) {}

  registrar(estado: EstadoAprovechamiento): void {
    this.guardando.set(true);
    this.postulacionService.registrarAprovechamiento(this.postulacion().id, estado).subscribe({
      next: po => { this.guardando.set(false); this.actualizado.emit(po); this.toast.notificar('Resultado guardado: ' + LABEL[po.estadoAprovechamiento], false); },
      error: err => { this.guardando.set(false); this.toast.notificar(err.mensaje || 'No se pudo guardar el resultado', true); },
    });
  }
}
