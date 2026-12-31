import { Component, computed, input, output, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProgramaService } from '../../../../application/services/programa.service';
import { EstadoPrograma, ProgramaResponse } from '../../../../domain/models/programa.model';
import { EstadoPaso, PasoConfiguracion, RevisionPaso, puedeAbrirse } from '../../../../domain/rules/configuracion-programa';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';
import { SeccionEncabezadoComponent } from './seccion-encabezado';

const ETAPAS: { estado: EstadoPrograma; titulo: string; explicacion: string; accion: string }[] = [
  { estado: 'BORRADOR', titulo: 'Borrador', explicacion: 'Lo estás preparando. No aparece entre las convocatorias ni recibe postulaciones.', accion: 'Volver a borrador' },
  { estado: 'ABIERTO', titulo: 'Abierto', explicacion: 'Aparece en la página principal y recibe postulaciones.', accion: 'Abrir a postulaciones' },
  { estado: 'ACTIVO', titulo: 'Activo', explicacion: 'Está en curso. Ya no recibe postulaciones y registras el avance de los beneficiarios.', accion: 'Pasar a activo' },
  { estado: 'CERRADO', titulo: 'Cerrado', explicacion: 'Terminó. Pasa solo a esta etapa después de la fecha de fin.', accion: 'Cerrar programa' },
];
const SENAL: Record<EstadoPaso, { texto: string; clase: string }> = {
  listo: { texto: 'Listo', clase: 'text-secondary' },
  recomendado: { texto: 'Conviene revisar', clase: 'text-amber-800' },
  falta: { texto: 'Falta', clase: 'text-error' },
};

/** Último paso: qué está listo, qué falta y en qué etapa está el programa. */
@Component({
  selector: 'app-programa-revision',
  imports: [RouterLink, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado titulo="Revisión y publicación">Comprueba cómo quedó cada paso. Cuando esté bien, abre el programa para que la gente pueda postular.</app-seccion-encabezado>

    @if (pasos().length === 0) {
      <p class="mt-6 text-on-surface-variant">{{ error() ? 'No se pudo revisar la configuración. Vuelve a entrar a este paso.' : 'Revisando la configuración...' }}</p>
    } @else {
      <dl class="mt-6 border-y border-outline-variant divide-y divide-outline-variant">
        @for (p of pasos(); track p.id) {
          <div class="py-3 grid grid-cols-[1fr_auto] gap-x-4 items-baseline">
            <dt class="font-semibold">{{ titulos()[p.id] }}</dt>
            <dd class="text-on-surface-variant row-start-2 col-span-2"><span class="font-semibold" [class]="SENAL[p.estado].clase">{{ SENAL[p.estado].texto }}.</span> {{ p.detalle }}</dd>
            <dd><button type="button" (click)="irA.emit(p.id)" [attr.aria-label]="'Editar ' + titulos()[p.id]" class="text-primary font-semibold hover:underline">{{ p.estado === 'listo' ? 'Editar' : 'Completar' }}</button></dd>
          </div>
        }
      </dl>
      <a [routerLink]="['/programas', programa().id]" target="_blank" class="inline-block mt-4 text-primary font-semibold hover:underline">Ver la convocatoria como la verá el público</a>
    }

    <h3 class="mt-10 text-lg font-semibold">Etapa del programa</h3>
    <ol class="mt-3 border border-outline-variant rounded-lg divide-y divide-outline-variant">
      @for (e of ETAPAS; track e.estado) {
        @let actual = programa().estado === e.estado;
        <li class="p-4 flex items-center justify-between gap-4 flex-wrap" [class.bg-primary-fixed]="actual" [attr.aria-current]="actual ? 'step' : null">
          <div class="flex-1 min-w-[14rem]">
            <p class="font-semibold">{{ e.titulo }}@if (actual) { <span class="font-normal text-on-surface-variant"> · etapa actual</span> }</p>
            <p class="text-sm text-on-surface-variant">{{ e.explicacion }}</p>
          </div>
          @if (!actual) {
            <button type="button" (click)="cambiar(e.estado)" [disabled]="cambiando() || (e.estado === 'ABIERTO' && !abrible())"
              class="px-4 py-2 rounded-lg font-semibold transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
              [class]="e.estado === siguiente() ? 'bg-primary text-white hover:bg-primary-dark' : 'border border-outline-variant text-on-surface-variant hover:bg-surface-low'">{{ e.accion }}</button>
          }
        </li>
      }
    </ol>
    @if (programa().estado !== 'ABIERTO' && pasos().length > 0 && !abrible()) {
      <p class="mt-3 text-sm text-error">Para abrirlo, completa antes los pasos marcados como «Falta».</p>
    }
  </section>
  `,
})
export class ProgramaRevisionComponent {
  programa = input.required<ProgramaResponse>();
  pasos = input.required<RevisionPaso[]>();
  titulos = input.required<Record<PasoConfiguracion, string>>();
  error = input(false);
  irA = output<PasoConfiguracion>();
  actualizado = output<ProgramaResponse>();

  ETAPAS = ETAPAS;
  SENAL = SENAL;
  cambiando = signal(false);
  abrible = computed(() => puedeAbrirse(this.pasos()));
  /** La etapa que sigue naturalmente: es la única acción destacada. */
  siguiente = computed(() => ETAPAS[ETAPAS.findIndex(e => e.estado === this.programa().estado) + 1]?.estado);

  constructor(private programaService: ProgramaService, private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  async cambiar(estado: EstadoPrograma): Promise<void> {
    const etapa = ETAPAS.find(e => e.estado === estado)!;
    const avisos = estado === 'ABIERTO' ? this.pasos().filter(p => p.estado === 'recomendado').map(p => `• ${this.titulos()[p.id]}: ${p.detalle}`) : [];
    const confirmado = await this.confirmDialog.confirmar({
      titulo: etapa.accion,
      mensaje: etapa.explicacion + (avisos.length ? '\n\nAntes conviene revisar:\n' + avisos.join('\n') : ''),
      textoConfirmar: etapa.accion,
    });
    if (!confirmado) return;

    this.cambiando.set(true);
    this.programaService.cambiarEstado(this.programa().id, estado).subscribe({
      next: (p) => { this.cambiando.set(false); this.actualizado.emit(p); this.toast.notificar(`El programa ahora está en la etapa «${etapa.titulo}»`, false); },
      error: (err) => { this.cambiando.set(false); this.toast.notificar(err.mensaje || 'No se pudo cambiar la etapa', true); },
    });
  }
}
