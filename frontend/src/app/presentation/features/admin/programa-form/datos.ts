import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ProgramaRequest } from '../../../../domain/models/programa.model';
import { hoy } from '../../../../domain/rules/fechas';
import { SeccionEncabezadoComponent } from './seccion-encabezado';
import { ESTILOS_CAMPO } from './estilos-campo';

export type CampoRequerido = 'nombre' | 'fechaInicio' | 'fechaFin' | 'cuposDisponibles';

export function camposInvalidos(form: ProgramaRequest): CampoRequerido[] {
  const invalidos: CampoRequerido[] = [];
  if (!form.nombre.trim()) invalidos.push('nombre');
  if (!form.fechaInicio) invalidos.push('fechaInicio');
  if (!form.fechaFin) invalidos.push('fechaFin');
  if (!form.cuposDisponibles || form.cuposDisponibles < 1) invalidos.push('cuposDisponibles');
  return invalidos;
}

@Component({
  selector: 'app-programa-datos',
  imports: [FormsModule, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado titulo="Datos generales">Lo básico para identificar el programa. Los cupos limitan cuántas personas pueden postular.</app-seccion-encabezado>
    <div class="space-y-5 max-w-xl mt-6">
      <div>
        <label class="block text-sm font-semibold mb-1.5">Nombre del programa *</label>
        <input [(ngModel)]="form().nombre" (ngModelChange)="corregido('nombre')"
          class="campo" [class.campo-invalido]="invalidos().includes('nombre')" placeholder="Ej: Diplomado en Educación Intercultural" />
        @if (invalidos().includes('nombre')) { <p class="text-xs text-error mt-1">Campo requerido</p> }
      </div>
      <div class="grid grid-cols-2 gap-4">
        <div>
          <label class="block text-sm font-semibold mb-1.5">Tipo *</label>
          <select [(ngModel)]="form().tipo" class="campo">
            <option value="DIPLOMADO">Diplomado</option>
            <option value="CURSO">Curso</option>
            <option value="TALLER">Taller</option>
          </select>
        </div>
        <div>
          <label class="block text-sm font-semibold mb-1.5">Edición</label>
          <input [(ngModel)]="form().edicion" class="campo" placeholder="Ej: 2026-I" maxlength="10" />
        </div>
        <div>
          <label class="block text-sm font-semibold mb-1.5">Fecha inicio *</label>
          <input type="date" [(ngModel)]="form().fechaInicio" (ngModelChange)="corregido('fechaInicio')"
            class="campo" [class.campo-invalido]="invalidos().includes('fechaInicio')" />
          @if (invalidos().includes('fechaInicio')) { <p class="text-xs text-error mt-1">Campo requerido</p> }
        </div>
        <div>
          <label class="block text-sm font-semibold mb-1.5">Fecha fin *</label>
          <input type="date" [(ngModel)]="form().fechaFin" (ngModelChange)="corregido('fechaFin')"
            [min]="hoy" class="campo" [class.campo-invalido]="invalidos().includes('fechaFin')" />
          @if (invalidos().includes('fechaFin')) { <p class="text-xs text-error mt-1">Campo requerido</p> }
        </div>
        <div>
          <label class="block text-sm font-semibold mb-1.5">Cupos disponibles *</label>
          <input type="number" min="1" [(ngModel)]="form().cuposDisponibles" (ngModelChange)="corregido('cuposDisponibles')"
            class="campo" [class.campo-invalido]="invalidos().includes('cuposDisponibles')" placeholder="30" />
          @if (invalidos().includes('cuposDisponibles')) { <p class="text-xs text-error mt-1">Debe ser al menos 1</p> }
        </div>
      </div>
    </div>
  </section>
  `,
  styles: [ESTILOS_CAMPO],
})
export class ProgramaDatosComponent {
  /** El formulario es del componente padre, que lo guarda; aquí solo se edita. */
  form = input.required<ProgramaRequest>();
  invalidos = model<CampoRequerido[]>([]);
  hoy = hoy();

  corregido(campo: CampoRequerido): void {
    this.invalidos.update(l => l.filter(c => c !== campo));
  }
}
