import { Component, OnInit, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PreguntaService } from '../../../../application/services/pregunta.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';
import { PreguntaResponse } from '../../../../domain/models/pregunta.model';
import { SeccionEncabezadoComponent } from './seccion-encabezado';
import { ESTILOS_CAMPO } from './estilos-campo';

@Component({
  selector: 'app-programa-preguntas',
  imports: [FormsModule, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado icono="quiz" titulo="Preguntas de postulación">El postulante responderá estas preguntas con texto. El evaluador las leerá para calificar los criterios.</app-seccion-encabezado>
    <div class="space-y-2 my-6 max-w-2xl">
      @for (q of preguntas(); track q.id) {
        <div class="flex items-center justify-between gap-3 rounded-xl border border-outline-variant px-5 py-3">
          <p class="font-medium text-sm text-on-surface flex-1">{{ q.orden }}. {{ q.enunciado }}</p>
          <button (click)="eliminarPregunta(q)" class="text-error hover:bg-error-container rounded-lg p-1.5 transition-colors shrink-0" title="Eliminar" aria-label="Eliminar pregunta"><span class="material-symbols-outlined text-[18px]">delete</span></button>
        </div>
      } @empty { <p class="text-sm text-on-surface-variant italic">Sin preguntas aún.</p> }
    </div>
    <div class="bg-surface rounded-xl border border-outline-variant p-4 space-y-3 max-w-2xl">
      <textarea [(ngModel)]="nuevaPregunta" rows="2" class="campo w-full" placeholder="Ej: ¿Cuántas veces hiciste voluntariado y cuál te gustó más? Describe tu experiencia."></textarea>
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

  constructor(private preguntaService: PreguntaService, private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  ngOnInit(): void {
    this.preguntaService.listarPorPrograma(this.idPrograma()).subscribe(q => this.preguntas.set(q));
  }

  agregarPregunta(): void {
    const idPrograma = this.idPrograma();
    if (!this.nuevaPregunta.trim()) return;
    const orden = this.preguntas().length + 1;
    this.preguntaService.crear({ idPrograma, enunciado: this.nuevaPregunta.trim(), orden }).subscribe({
      next: (q) => { this.preguntas.update(l => [...l, q]); this.nuevaPregunta = ''; this.toast.notificar('Pregunta agregada', false); },
      error: (err) => this.toast.notificar(err.mensaje || 'Error al agregar pregunta', true),
    });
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
