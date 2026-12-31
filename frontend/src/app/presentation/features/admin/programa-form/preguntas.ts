import { Component, OnInit, computed, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PreguntaService } from '../../../../application/services/pregunta.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';
import { PreguntaResponse, TipoRespuesta } from '../../../../domain/models/pregunta.model';
import { NOMBRE_TIPO, admiteRango, esSeleccion, puedeCondicionar, rangoLegible, respuestaLegible } from '../../../../domain/rules/respuestas';
import { SeccionEncabezadoComponent } from './seccion-encabezado';
import { ESTILOS_CAMPO } from './estilos-campo';

@Component({
  selector: 'app-programa-preguntas',
  imports: [FormsModule, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado titulo="Preguntas">Lo que cada postulante responde y el evaluador lee para calificar. Elige el tipo de respuesta y el sistema no aceptará otra cosa. Si no necesitas ninguna, continúa.</app-seccion-encabezado>
    <div class="space-y-2 my-6 max-w-2xl">
      @for (q of preguntas(); track q.id) {
        <div class="flex items-center justify-between gap-3 rounded-xl border border-outline-variant px-5 py-3">
          <div class="flex-1 min-w-0">
            <p class="font-medium text-sm text-on-surface">{{ $index + 1 }}. {{ q.enunciado }}</p>
            <div class="flex flex-wrap items-center gap-2 mt-1.5">
              <span class="px-2 py-0.5 etiqueta bg-primary-fixed text-primary">{{ NOMBRE_TIPO[q.tipo] }}</span>
              <span class="px-2 py-0.5 etiqueta" [class]="q.obligatoria ? 'bg-primary-fixed text-primary' : 'bg-surface-high text-on-surface-variant'">{{ q.obligatoria ? 'Obligatoria' : 'Opcional' }}</span>
              @if (detalle(q)) { <span class="text-xs text-on-surface-variant">{{ detalle(q) }}</span> }
            </div>
            @if (condicionDe(q); as c) { <p class="text-xs text-on-surface-variant mt-1">{{ c }}</p> }
          </div>
          <button (click)="eliminarPregunta(q)" class="text-error hover:bg-error-container rounded-lg p-1.5 transition-colors shrink-0" title="Eliminar" aria-label="Eliminar pregunta"><span class="material-symbols-outlined text-[18px]">delete</span></button>
        </div>
      } @empty { <p class="text-sm text-on-surface-variant italic">Todavía no haces ninguna pregunta.</p> }
    </div>
    @if (sugerencias().length > 0) {
      <p class="mt-6 mb-2 text-sm text-on-surface-variant">Ejemplos. Elige uno para adaptarlo abajo:</p>
      <div class="flex flex-wrap gap-2 mb-4">
        @for (s of sugerencias(); track s.enunciado) {
          <button type="button" (click)="usarSugerencia(s)" class="px-3 py-1.5 rounded-lg border border-outline-variant text-sm font-semibold text-primary hover:bg-primary-fixed transition-colors text-left">{{ s.enunciado }}</button>
        }
      </div>
    }
    <div class="bg-surface rounded-xl border border-outline-variant p-4 space-y-3 max-w-2xl">
      <textarea [(ngModel)]="nuevaPregunta" rows="2" class="campo w-full" placeholder="Ej: ¿Cuántas veces hiciste voluntariado y cuál te gustó más? Describe tu experiencia." aria-label="Pregunta"></textarea>
      <div class="grid sm:grid-cols-2 gap-3">
        <select [(ngModel)]="tipo" class="campo" aria-label="Tipo de respuesta">
          @for (t of tipos; track t) { <option [value]="t">{{ NOMBRE_TIPO[t] }}</option> }
        </select>
        <select [(ngModel)]="obligatoria" class="campo" aria-label="Obligatoriedad"><option [ngValue]="true">Obligatoria</option><option [ngValue]="false">Opcional</option></select>
      </div>
      @if (esSeleccion(tipo)) {
        <textarea [(ngModel)]="opciones" rows="4" class="campo" placeholder="Una opción por línea" aria-label="Opciones, una por línea"></textarea>
      }
      @if (admiteRango(tipo)) {
        <div class="grid sm:grid-cols-2 gap-3">
          <label class="text-xs text-on-surface-variant">{{ tipo === 'FECHA' ? 'Desde (opcional)' : 'Mínimo (opcional)' }}
            <input [(ngModel)]="minimo" [type]="tipo === 'FECHA' ? 'date' : 'text'" class="campo mt-1" /></label>
          <label class="text-xs text-on-surface-variant">{{ tipo === 'FECHA' ? 'Hasta (opcional)' : 'Máximo (opcional)' }}
            <input [(ngModel)]="maximo" [type]="tipo === 'FECHA' ? 'date' : 'text'" class="campo mt-1" /></label>
        </div>
      }
      @if (posiblesCondiciones().length > 0) {
        <div class="grid sm:grid-cols-2 gap-3">
          <select [(ngModel)]="idCondicion" (ngModelChange)="valorCondicion = null" class="campo" aria-label="Cuándo se muestra">
            <option [ngValue]="null">Mostrar siempre</option>
            @for (c of posiblesCondiciones(); track c.id) { <option [ngValue]="c.id">Solo según: {{ c.enunciado }}</option> }
          </select>
          @if (idCondicion !== null) {
            <select [(ngModel)]="valorCondicion" class="campo" aria-label="Respuesta que la muestra">
              <option [ngValue]="null">Si responde...</option>
              @for (v of valoresCondicion(); track v) { <option [ngValue]="v">{{ v === 'SI' ? 'Sí' : v === 'NO' ? 'No' : v }}</option> }
            </select>
          }
        </div>
      }
      <button (click)="agregarPregunta()" class="w-full py-2.5 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors text-sm flex items-center justify-center gap-1">
        <span class="material-symbols-outlined text-[18px]">add</span> Agregar pregunta
      </button>
    </div>
  </section>
  `,
  styles: [ESTILOS_CAMPO],
})
export class ProgramaPreguntasComponent implements OnInit {
  idPrograma = input.required<number>();
  preguntas = signal<PreguntaResponse[]>([]);
  nuevaPregunta = '';
  tipo: TipoRespuesta = 'TEXTO';
  obligatoria = true;
  opciones = '';
  minimo = '';
  maximo = '';
  idCondicion: number | null = null;
  valorCondicion: string | null = null;

  private ejemplos: { enunciado: string; tipo: TipoRespuesta; opciones?: string; minimo?: string; maximo?: string }[] = [
    { enunciado: '¿Por qué quieres participar en este programa?', tipo: 'TEXTO' },
    { enunciado: '¿Tienes experiencia laboral en el área?', tipo: 'BOOLEANO' },
    { enunciado: '¿Cuántos años de experiencia tienes?', tipo: 'NUMERO', minimo: '0', maximo: '60' },
    { enunciado: '¿Qué lenguas hablas?', tipo: 'SELECCION_MULTIPLE', opciones: 'Castellano\nQuechua\nAymara\nGuaraní\nOtra' },
  ];
  sugerencias = computed(() => this.ejemplos.filter(e => !this.preguntas().some(q => q.enunciado === e.enunciado)));
  posiblesCondiciones = computed(() => this.preguntas().filter(q => puedeCondicionar(q.tipo)));

  readonly NOMBRE_TIPO = NOMBRE_TIPO;
  readonly tipos = Object.keys(NOMBRE_TIPO) as TipoRespuesta[];
  readonly esSeleccion = esSeleccion;
  readonly admiteRango = admiteRango;

  constructor(private preguntaService: PreguntaService, private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  ngOnInit(): void {
    this.preguntaService.listarPorPrograma(this.idPrograma()).subscribe(q => this.preguntas.set(q));
  }

  // Solo llena el formulario: se agrega cuando la persona lo revisa y confirma.
  usarSugerencia(s: { enunciado: string; tipo: TipoRespuesta; opciones?: string; minimo?: string; maximo?: string }): void {
    this.limpiar();
    this.nuevaPregunta = s.enunciado;
    this.tipo = s.tipo;
    this.opciones = s.opciones ?? '';
    this.minimo = s.minimo ?? '';
    this.maximo = s.maximo ?? '';
  }

  agregarPregunta(): void {
    const idPrograma = this.idPrograma();
    if (!this.nuevaPregunta.trim()) return;
    const opciones = this.opciones.split('\n').map(o => o.trim()).filter(Boolean);
    if (esSeleccion(this.tipo) && opciones.length < 2) { this.toast.notificar('Escribe al menos dos opciones, una por línea', true); return; }
    if (this.idCondicion !== null && this.valorCondicion === null) { this.toast.notificar('Elige con qué respuesta se muestra la pregunta', true); return; }

    // El mayor + 1 y no la cantidad: tras eliminar una, la cantidad repetiría un orden ya usado.
    const orden = Math.max(0, ...this.preguntas().map(q => q.orden)) + 1;
    this.preguntaService.crear({
      idPrograma, enunciado: this.nuevaPregunta.trim(), orden, tipo: this.tipo, obligatoria: this.obligatoria,
      ...(esSeleccion(this.tipo) && { opciones }),
      ...(admiteRango(this.tipo) && { minimo: this.minimo.trim(), maximo: this.maximo.trim() }),
      ...(this.idCondicion !== null && { idPreguntaCondicion: this.idCondicion, valorCondicion: this.valorCondicion! }),
    }).subscribe({
      next: (q) => { this.preguntas.update(l => [...l, q]); this.limpiar(); this.toast.notificar('Pregunta agregada', false); },
      error: (err) => this.toast.notificar(err.mensaje || 'Error al agregar pregunta', true),
    });
  }

  valoresCondicion(): string[] {
    const condicion = this.preguntas().find(q => q.id === this.idCondicion);
    return condicion?.tipo === 'BOOLEANO' ? ['SI', 'NO'] : condicion?.opciones ?? [];
  }

  detalle(q: PreguntaResponse): string {
    return esSeleccion(q.tipo) ? q.opciones.join(' · ') : rangoLegible(q);
  }

  condicionDe(q: PreguntaResponse): string | null {
    const condicion = this.preguntas().find(p => p.id === q.idPreguntaCondicion);
    return condicion ? `Solo si en "${condicion.enunciado}" responde: ${respuestaLegible(condicion.tipo, q.valorCondicion!)}` : null;
  }

  private limpiar(): void {
    this.nuevaPregunta = this.opciones = this.minimo = this.maximo = '';
    this.tipo = 'TEXTO';
    this.obligatoria = true;
    this.idCondicion = this.valorCondicion = null;
  }

  async eliminarPregunta(q: PreguntaResponse): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Eliminar pregunta',
      mensaje: `¿Eliminar la pregunta "${q.enunciado}"?`,
      textoConfirmar: 'Eliminar',
      peligroso: true,
    });
    if (!confirmado) return;

    this.preguntaService.eliminar(q.id).subscribe({
      next: () => { this.preguntas.update(l => l.filter(x => x.id !== q.id)); this.toast.notificar('Pregunta eliminada', false); },
      error: (err) => this.toast.notificar(err.mensaje || 'Error al eliminar', true),
    });
  }
}
