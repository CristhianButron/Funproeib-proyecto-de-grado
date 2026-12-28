import { Component, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CriterioService } from '../../../../application/services/criterio.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';
import { CriterioEvaluacionResponse } from '../../../../domain/models/evaluacion.model';
import { SeccionEncabezadoComponent } from './seccion-encabezado';
import { ESTILOS_CAMPO } from './estilos-campo';

@Component({
  selector: 'app-programa-criterios',
  imports: [FormsModule, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado icono="checklist" titulo="Criterios de evaluación">Son los mismos para todos los programas. Cada uno se califica de 1 a 10, y el puntaje total se ajusta para sumar 100: hay <b>{{ criteriosActivos().length }}</b> activo(s), cada uno vale hasta <b>{{ valorPorCriterio() }}</b> pts.</app-seccion-encabezado>
    <div class="space-y-2 my-6 max-w-2xl">
      @for (c of criterios(); track c.id) {
        <div class="rounded-xl border border-outline-variant px-5 py-3" [class.opacity-50]="!c.activo">
          @if (editandoCriterioId() === c.id) {
            <input [(ngModel)]="edicionCriterio.nombreCriterio" class="campo mb-2" placeholder="Nombre" />
            <input [(ngModel)]="edicionCriterio.descripcion" class="campo mb-3" placeholder="Descripción (opcional)" />
            <div class="flex gap-2">
              <button (click)="guardarEdicionCriterio(c)" [disabled]="guardandoCriterio()" class="px-3 py-1.5 rounded-lg bg-primary text-white text-xs font-bold hover:bg-primary-dark transition-colors">Guardar</button>
              <button (click)="cancelarEdicionCriterio()" class="px-3 py-1.5 rounded-lg text-on-surface-variant hover:bg-surface-high text-xs font-semibold">Cancelar</button>
            </div>
          } @else {
            <div class="flex items-center justify-between gap-2">
              <div class="min-w-0">
                <p class="font-semibold text-sm text-on-surface">{{ c.orden }}. {{ c.nombreCriterio }}
                  @if (!c.activo) { <span class="ml-1 px-2 py-0.5 rounded-full text-xs font-bold bg-surface-high text-on-surface-variant">Inactivo</span> }
                </p>
                @if (c.descripcion) { <p class="text-xs text-on-surface-variant mt-0.5">{{ c.descripcion }}</p> }
              </div>
              <div class="flex items-center gap-1 shrink-0">
                <button (click)="iniciarEdicionCriterio(c)" class="px-2.5 py-1.5 rounded-lg text-primary hover:bg-primary-fixed text-xs font-semibold transition-colors">Editar</button>
                @if (c.activo) {
                  <button (click)="desactivarCriterio(c)" class="px-2.5 py-1.5 rounded-lg text-error hover:bg-error-container text-xs font-semibold transition-colors">Desactivar</button>
                } @else {
                  <button (click)="activarCriterio(c)" class="px-2.5 py-1.5 rounded-lg text-secondary hover:bg-secondary-light text-xs font-semibold transition-colors">Reactivar</button>
                }
                <button (click)="eliminarCriterio(c)" class="p-1.5 rounded-lg text-error hover:bg-error-container transition-colors" title="Eliminar criterio" aria-label="Eliminar criterio">
                  <span class="material-symbols-outlined text-[18px]">delete</span>
                </button>
              </div>
            </div>
          }
        </div>
      } @empty { <p class="text-sm text-on-surface-variant italic">Sin criterios aún.</p> }
    </div>
    <div class="grid grid-cols-2 gap-3 bg-surface rounded-xl border border-outline-variant p-4 max-w-2xl">
      <div class="col-span-2">
        <input [(ngModel)]="nuevoCriterio.nombreCriterio" (ngModelChange)="nombreCriterioInvalido.set(false)"
          class="campo w-full" [class.campo-invalido]="nombreCriterioInvalido()" placeholder="Nombre del criterio (ej: Trabajo en equipo)" />
        @if (nombreCriterioInvalido()) { <p class="text-xs text-error mt-1">Campo requerido</p> }
      </div>
      <input [(ngModel)]="nuevoCriterio.descripcion" class="campo col-span-2" placeholder="Descripción (opcional)" />
      <button (click)="agregarCriterio()" [disabled]="guardandoCriterio()" class="col-span-2 py-2.5 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors text-sm flex items-center justify-center gap-1">
        <span class="material-symbols-outlined text-[18px]">add</span> Agregar criterio
      </button>
    </div>
  </section>
  `,
  styles: [ESTILOS_CAMPO],
})
export class ProgramaCriteriosComponent implements OnInit {
  criterios = signal<CriterioEvaluacionResponse[]>([]);
  criteriosActivos = computed(() => this.criterios().filter(c => c.activo));
  valorPorCriterio = computed(() => {
    const n = this.criteriosActivos().length;
    return n > 0 ? (100 / n).toFixed(2) : '0.00';
  });
  nuevoCriterio = { nombreCriterio: '', descripcion: '' };
  editandoCriterioId = signal<number | null>(null);
  edicionCriterio = { nombreCriterio: '', descripcion: '' };
  guardandoCriterio = signal(false);
  nombreCriterioInvalido = signal(false);

  constructor(private criterioService: CriterioService, private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  ngOnInit(): void {
    this.criterioService.listarTodos().subscribe(c => this.criterios.set(c));
  }

  agregarCriterio(): void {
    if (!this.nuevoCriterio.nombreCriterio.trim()) { this.nombreCriterioInvalido.set(true); return; }
    this.guardandoCriterio.set(true);
    this.criterioService.crear({
      nombreCriterio: this.nuevoCriterio.nombreCriterio.trim(),
      descripcion: this.nuevoCriterio.descripcion.trim() || undefined,
    }).subscribe({
      next: (c) => {
        this.guardandoCriterio.set(false);
        this.criterios.update(l => [...l, c]);
        this.nuevoCriterio = { nombreCriterio: '', descripcion: '' };
        this.toast.notificar(`Criterio agregado. Ahora cada criterio activo vale ${this.valorPorCriterio()} puntos.`, false);
      },
      error: (err) => { this.guardandoCriterio.set(false); this.toast.notificar(err.mensaje || 'Error al agregar el criterio', true); },
    });
  }

  iniciarEdicionCriterio(c: CriterioEvaluacionResponse): void {
    this.editandoCriterioId.set(c.id);
    this.edicionCriterio = { nombreCriterio: c.nombreCriterio, descripcion: c.descripcion ?? '' };
  }

  cancelarEdicionCriterio(): void {
    this.editandoCriterioId.set(null);
  }

  guardarEdicionCriterio(c: CriterioEvaluacionResponse): void {
    if (!this.edicionCriterio.nombreCriterio.trim()) { this.toast.notificar('El nombre no puede quedar vacío', true); return; }
    this.guardandoCriterio.set(true);
    this.criterioService.actualizar(c.id, {
      nombreCriterio: this.edicionCriterio.nombreCriterio.trim(),
      descripcion: this.edicionCriterio.descripcion.trim() || undefined,
    }).subscribe({
      next: (actualizado) => {
        this.guardandoCriterio.set(false);
        this.criterios.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
        this.editandoCriterioId.set(null);
        this.toast.notificar('Criterio actualizado', false);
      },
      error: (err) => { this.guardandoCriterio.set(false); this.toast.notificar(err.mensaje || 'Error al actualizar el criterio', true); },
    });
  }

  desactivarCriterio(c: CriterioEvaluacionResponse): void {
    this.criterioService.cambiarActivo(c.id, false).subscribe({
      next: (actualizado) => {
        this.criterios.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
        this.toast.notificar(`Criterio desactivado. Ahora cada criterio activo vale ${this.valorPorCriterio()} puntos.`, false);
      },
      error: (err) => this.toast.notificar(err.mensaje || 'Error al desactivar el criterio', true),
    });
  }

  activarCriterio(c: CriterioEvaluacionResponse): void {
    this.criterioService.cambiarActivo(c.id, true).subscribe({
      next: (actualizado) => {
        this.criterios.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
        this.toast.notificar(`Criterio reactivado. Ahora cada criterio activo vale ${this.valorPorCriterio()} puntos.`, false);
      },
      error: (err) => this.toast.notificar(err.mensaje || 'Error al reactivar el criterio', true),
    });
  }

  // A diferencia de desactivarCriterio (oculta sin tocar historial), esto borra del todo; el backend lo rechaza si ya se usó.
  async eliminarCriterio(c: CriterioEvaluacionResponse): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Eliminar criterio',
      mensaje: `¿Eliminar el criterio "${c.nombreCriterio}"? Solo se puede si nunca se usó para calificar a nadie.`,
      textoConfirmar: 'Eliminar',
      peligroso: true,
    });
    if (!confirmado) return;

    this.criterioService.eliminar(c.id).subscribe({
      next: () => {
        this.criterios.update(l => l.filter(x => x.id !== c.id));
        this.toast.notificar(`Criterio eliminado. Ahora cada criterio activo vale ${this.valorPorCriterio()} puntos.`, false);
      },
      error: (err) => this.toast.notificar(err.mensaje || 'No se pudo eliminar el criterio', true),
    });
  }
}
