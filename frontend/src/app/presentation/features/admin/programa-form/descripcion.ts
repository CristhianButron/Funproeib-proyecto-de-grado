import { Component, input } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProgramaRequest } from '../../../../domain/models/programa.model';
import { SeccionEncabezadoComponent } from './seccion-encabezado';
import { ESTILOS_CAMPO } from './estilos-campo';

@Component({
  selector: 'app-programa-descripcion',
  imports: [FormsModule, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado icono="description" titulo="Descripción pública">Esto es lo que verá cualquier visitante en la convocatoria completa antes de postularse.</app-seccion-encabezado>
    <div class="max-w-xl mt-6">
      <div class="mb-6">
        <label class="block text-sm font-semibold mb-1.5">Descripción general</label>
        <textarea [(ngModel)]="form().descripcion" rows="4" class="campo w-full" placeholder="Describe de qué se trata el programa, a quién está dirigido, etc."></textarea>
      </div>

      <div>
        <label class="block text-sm font-semibold mb-2">Módulos</label>
        <div class="space-y-2 mb-3">
          @for (m of form().modulos; track $index; let i = $index) {
            <div class="flex items-center justify-between rounded-xl border border-outline-variant px-4 py-2.5">
              <span class="text-sm font-medium text-on-surface flex items-center gap-2">
                <span class="material-symbols-outlined text-[18px] text-primary">menu_book</span>{{ m }}
              </span>
              <button (click)="quitarModulo(i)" class="text-error hover:bg-error-container rounded-lg p-1.5 transition-colors" title="Quitar" aria-label="Quitar módulo"><span class="material-symbols-outlined text-[16px]">close</span></button>
            </div>
          } @empty { <p class="text-sm text-on-surface-variant italic">Sin módulos aún.</p> }
        </div>
        <div class="flex gap-2">
          <input [(ngModel)]="nuevoModulo" (keydown.enter)="$event.preventDefault(); agregarModulo()" class="campo flex-1" placeholder="Ej: Módulo 1: Fundamentos" />
          <button (click)="agregarModulo()" class="px-4 rounded-xl bg-primary text-white font-semibold hover:bg-primary-dark transition-colors text-sm flex items-center gap-1 shrink-0">
            <span class="material-symbols-outlined text-[18px]">add</span> Agregar
          </button>
        </div>
      </div>
    </div>
  </section>
  `,
  styles: [ESTILOS_CAMPO],
})
export class ProgramaDescripcionComponent {
  form = input.required<ProgramaRequest>();
  nuevoModulo = '';

  agregarModulo(): void {
    const v = this.nuevoModulo.trim();
    if (!v) return;
    this.form().modulos = [...(this.form().modulos ?? []), v];
    this.nuevoModulo = '';
  }

  quitarModulo(i: number): void {
    this.form().modulos = (this.form().modulos ?? []).filter((_, idx) => idx !== i);
  }
}
