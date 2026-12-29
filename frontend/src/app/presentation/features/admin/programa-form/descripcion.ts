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
    <app-seccion-encabezado titulo="Convocatoria">Lo que leerá cualquier persona antes de postular. Los módulos también sirven para registrar después el avance de cada beneficiario.</app-seccion-encabezado>
    <div class="max-w-xl mt-6">
      <div class="mb-6">
        <label class="block text-sm font-semibold mb-1.5">Descripción general</label>
        <textarea [(ngModel)]="form().descripcion" rows="4" class="campo w-full" placeholder="Describe de qué se trata el programa, a quién está dirigido, etc."></textarea>
      </div>

      <div>
        <label class="block text-sm font-semibold mb-2">Módulos</label>
        <div class="space-y-2 mb-3">
          @for (m of form().modulos; track $index; let i = $index) {
            <div class="flex items-center gap-1 rounded-xl border border-outline-variant px-3 py-2">
              <span class="text-sm font-bold text-primary w-6 shrink-0">{{ i + 1 }}.</span>
              <input [(ngModel)]="m.nombre" maxlength="255" class="flex-1 min-w-0 text-sm font-medium outline-none rounded px-1 py-1 focus:bg-surface-low" [attr.aria-label]="'Nombre del módulo ' + (i + 1)" />
              <button type="button" (click)="mover(i, -1)" [disabled]="i === 0" class="text-primary hover:bg-surface-low rounded-lg p-1.5 disabled:opacity-30" title="Subir" aria-label="Subir módulo"><span class="material-symbols-outlined text-[16px]">arrow_upward</span></button>
              <button type="button" (click)="mover(i, 1)" [disabled]="i === form().modulos!.length - 1" class="text-primary hover:bg-surface-low rounded-lg p-1.5 disabled:opacity-30" title="Bajar" aria-label="Bajar módulo"><span class="material-symbols-outlined text-[16px]">arrow_downward</span></button>
              <button (click)="quitarModulo(i)" class="text-error hover:bg-error-container rounded-lg p-1.5 transition-colors" title="Quitar" aria-label="Quitar módulo"><span class="material-symbols-outlined text-[16px]">close</span></button>
            </div>
          } @empty { <p class="text-sm text-on-surface-variant italic">Sin módulos aún.</p> }
        </div>
        <div class="flex gap-2">
          <input [(ngModel)]="nuevoModulo" (keydown.enter)="$event.preventDefault(); agregarModulo()" maxlength="255" class="campo flex-1" placeholder="Ej: Módulo 1: Fundamentos" />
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
    this.form().modulos = [...(this.form().modulos ?? []), { nombre: v }];
    this.nuevoModulo = '';
  }

  mover(i: number, paso: 1 | -1): void {
    const lista = [...(this.form().modulos ?? [])];
    [lista[i], lista[i + paso]] = [lista[i + paso], lista[i]];
    this.form().modulos = lista;
  }

  quitarModulo(i: number): void {
    this.form().modulos = (this.form().modulos ?? []).filter((_, idx) => idx !== i);
  }
}
