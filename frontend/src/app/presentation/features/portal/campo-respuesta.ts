import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PreguntaResponse } from '../../../domain/models/pregunta.model';
import { rangoLegible } from '../../../domain/rules/respuestas';

// El control adecuado para el tipo de cada pregunta. El valor viaja como texto, en el formato que guarda el servidor.
@Component({
  selector: 'app-campo-respuesta',
  imports: [FormsModule],
  template: `
    @let q = pregunta();
    @switch (q.tipo) {
      @case ('NUMERO') {
        <input type="text" inputmode="decimal" [(ngModel)]="valor" class="campo" [class.campo-invalido]="invalido()" [attr.aria-label]="q.enunciado" placeholder="Escribe un número" />
      }
      @case ('FECHA') {
        <input type="date" [(ngModel)]="valor" [min]="q.minimo ?? ''" [max]="q.maximo ?? ''" class="campo" [class.campo-invalido]="invalido()" [attr.aria-label]="q.enunciado" />
      }
      @case ('BOOLEANO') {
        <div role="radiogroup" [attr.aria-label]="q.enunciado" class="flex gap-5 text-sm">
          <label class="flex items-center gap-2"><input type="radio" [name]="'preg-' + q.id" value="SI" [(ngModel)]="valor" /> Sí</label>
          <label class="flex items-center gap-2"><input type="radio" [name]="'preg-' + q.id" value="NO" [(ngModel)]="valor" /> No</label>
        </div>
      }
      @case ('SELECCION_UNICA') {
        <div role="radiogroup" [attr.aria-label]="q.enunciado" class="space-y-1.5 text-sm">
          @for (o of q.opciones; track o) {
            <label class="flex items-center gap-2"><input type="radio" [name]="'preg-' + q.id" [value]="o" [(ngModel)]="valor" /> {{ o }}</label>
          }
        </div>
      }
      @case ('SELECCION_MULTIPLE') {
        <div role="group" [attr.aria-label]="q.enunciado" class="space-y-1.5 text-sm">
          @for (o of q.opciones; track o) {
            <label class="flex items-center gap-2"><input type="checkbox" [checked]="elegidas().includes(o)" (change)="alternar(o)" /> {{ o }}</label>
          }
        </div>
      }
      @default {
        <textarea [(ngModel)]="valor" rows="3" class="campo w-full" [class.campo-invalido]="invalido()" [attr.aria-label]="q.enunciado" placeholder="Escribe tu respuesta..."></textarea>
      }
    }
    @if (rango(q); as r) { <p class="text-xs text-on-surface-variant mt-1">{{ r }}</p> }
  `,
  styles: [`
    .campo { padding:.4rem .6rem; border:1px solid #c5c5d3; border-radius:.5rem; outline:none; font-size:.85rem; }
    .campo:focus { border-color:#1d4e74; box-shadow:0 0 0 2px rgba(29,78,116,.2); }
    .campo-invalido { border-color:#ba1a1a; }
  `],
})
export class CampoRespuestaComponent {
  pregunta = input.required<PreguntaResponse>();
  invalido = input(false);
  valor = model<string>('');
  rango = rangoLegible;

  elegidas(): string[] {
    return this.valor() ? this.valor().split('\n') : [];
  }

  alternar(opcion: string): void {
    const actuales = this.elegidas();
    this.valor.set((actuales.includes(opcion) ? actuales.filter(o => o !== opcion) : [...actuales, opcion]).join('\n'));
  }
}
