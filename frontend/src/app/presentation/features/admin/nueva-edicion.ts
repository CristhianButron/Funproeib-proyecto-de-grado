import { Component, OnInit, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProgramaService } from '../../../application/services/programa.service';
import { NuevaEdicionRequest, ProgramaResponse } from '../../../domain/models/programa.model';
import { hoy } from '../../../domain/rules/fechas';
import { ESTILOS_CAMPO } from './programa-form/estilos-campo';

/** Ventana que pide solo lo que cambia al copiar un programa. */
@Component({
  selector: 'app-nueva-edicion',
  imports: [FormsModule],
  template: `
  <div class="fixed inset-0 z-[200] flex items-center justify-center bg-black/50 p-4" (click)="cerrar.emit()" (keydown.escape)="cerrar.emit()">
    <form role="dialog" aria-modal="true" aria-labelledby="titulo-nueva-edicion" (ngSubmit)="crear()" (click)="$event.stopPropagation()"
      class="bg-white w-full max-w-lg max-h-full overflow-y-auto rounded-2xl shadow-xl">
      <div class="p-6 space-y-4">
        <div>
          <h2 id="titulo-nueva-edicion" class="font-bold text-lg text-primary-dark">Crear nueva edición</h2>
          <p class="text-sm font-semibold">{{ programa().nombre }}{{ programa().edicion ? ' · Edición ' + programa().edicion : '' }}</p>
        </div>
        <p class="text-sm text-on-surface-variant">
          Se copian la descripción, los módulos, los documentos requeridos y las preguntas. No se copian postulantes ni resultados, y el programa anterior queda igual.
        </p>
        <div class="grid grid-cols-2 gap-4">
          <label class="block text-sm font-semibold">Nueva edición *
            <input name="edicion" [(ngModel)]="form.edicion" class="campo mt-1.5 font-normal" maxlength="10" placeholder="Ej: 2027-I" autofocus />
          </label>
          <label class="block text-sm font-semibold">Cupos disponibles *
            <input name="cupos" type="number" min="1" [(ngModel)]="form.cuposDisponibles" class="campo mt-1.5 font-normal" />
          </label>
          <label class="block text-sm font-semibold">Fecha inicio *
            <input name="inicio" type="date" [(ngModel)]="form.fechaInicio" class="campo mt-1.5 font-normal" />
          </label>
          <label class="block text-sm font-semibold">Fecha fin *
            <input name="fin" type="date" [min]="form.fechaInicio || hoy" [(ngModel)]="form.fechaFin" class="campo mt-1.5 font-normal" />
          </label>
        </div>
        @if (error()) { <p role="alert" class="text-sm text-error font-semibold">{{ error() }}</p> }
      </div>
      <div class="flex justify-end gap-2 px-6 py-4 bg-surface-low">
        <button type="button" (click)="cerrar.emit()" class="px-4 py-2 rounded-lg font-semibold text-on-surface-variant hover:bg-surface-high transition-colors">Cancelar</button>
        <button type="submit" [disabled]="guardando()" class="px-4 py-2 rounded-lg font-bold text-white bg-primary hover:bg-primary-dark transition-colors disabled:opacity-50">
          {{ guardando() ? 'Creando...' : 'Crear en borrador' }}
        </button>
      </div>
    </form>
  </div>
  `,
  styles: [ESTILOS_CAMPO],
})
export class NuevaEdicionComponent implements OnInit {
  programa = input.required<ProgramaResponse>();
  cerrar = output<void>();
  creada = output<ProgramaResponse>();

  form: NuevaEdicionRequest = { edicion: '', fechaInicio: '', fechaFin: '', cuposDisponibles: 1 };
  guardando = signal(false);
  error = signal('');
  hoy = hoy();

  constructor(private programaService: ProgramaService) {}

  ngOnInit(): void {
    this.form.cuposDisponibles = this.programa().cuposDisponibles;
  }

  crear(): void {
    if (this.guardando()) return;
    this.error.set(this.problema());
    if (this.error()) return;

    this.guardando.set(true);
    this.programaService.crearNuevaEdicion(this.programa().id, { ...this.form, edicion: this.form.edicion.trim() }).subscribe({
      next: (copia) => this.creada.emit(copia),
      error: (err) => { this.guardando.set(false); this.error.set(err.mensaje || 'No se pudo crear la edición'); },
    });
  }

  private problema(): string {
    const f = this.form;
    if (!f.edicion.trim() || !f.fechaInicio || !f.fechaFin) return 'Completa la edición y las dos fechas';
    if (!f.cuposDisponibles || f.cuposDisponibles < 1) return 'Los cupos deben ser al menos 1';
    if (f.fechaFin < f.fechaInicio) return 'La fecha de fin no puede ser anterior a la de inicio';
    if (f.fechaFin < this.hoy) return 'La fecha de fin no puede ser anterior a hoy';
    return '';
  }
}
