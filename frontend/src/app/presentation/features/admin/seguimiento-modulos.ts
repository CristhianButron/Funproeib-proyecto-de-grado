import { DatePipe } from '@angular/common';
import { Component, Input, OnChanges, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { AvanceModuloRequest, AvanceModuloResponse, EstadoModulo, SeguimientoResponse } from '../../../domain/models/seguimiento.model';
import { badgeModulo } from '../../shared/utils/estado-colores';
import { ToastService } from '../../shared/services/toast.service';
import { ESTILOS_CAMPO } from './programa-form/estilos-campo';

const LABEL_MODULO: Record<EstadoModulo, string> = {
  SIN_INFORMACION: 'Sin información', EN_CURSO: 'En curso', APROBADO: 'Aprobado', REPROBADO: 'Reprobado',
};

/** Avance de un beneficiario módulo por módulo; quien tiene permiso puede registrarlo. */
@Component({
  selector: 'app-seguimiento-modulos',
  imports: [DatePipe, FormsModule],
  template: `
    @if (error()) {
      <p class="text-sm text-error">No se pudo cargar el avance por módulo.</p>
    } @else if (seguimiento(); as s) {
      @if (s.resumen.porcentaje === null) {
        <p class="text-sm text-on-surface-variant">Este programa no tiene módulos. Se agregan en "Editar programa", sección "Descripción pública".</p>
      } @else {
        <div class="flex items-center gap-3 mb-1">
          <div class="flex-1 h-2.5 rounded-full bg-surface-high overflow-hidden" role="progressbar" aria-label="Avance del programa"
            aria-valuemin="0" aria-valuemax="100" [attr.aria-valuenow]="s.resumen.porcentaje">
            <div class="h-full bg-secondary" [style.width.%]="s.resumen.porcentaje"></div>
          </div>
          <span class="font-extrabold text-secondary">{{ s.resumen.porcentaje }} %</span>
        </div>
        <p class="text-xs text-on-surface-variant mb-4">
          Aprobados: {{ s.resumen.aprobados }} de {{ s.resumen.total }} · En curso: {{ s.resumen.enCurso }} · Reprobados: {{ s.resumen.reprobados }}
        </p>
        @if (s.resumen.sinInformacion > 0) {
          <p class="mb-4 p-3 rounded-lg bg-amber-100 text-amber-800 text-sm">
            {{ s.resumen.sinInformacion === 1 ? 'Falta registrar 1 módulo.' : 'Falta registrar ' + s.resumen.sinInformacion + ' módulos.' }}
            Sin información no significa reprobado.
          </p>
        }
        <ol class="space-y-2">
          @for (m of s.modulos; track m.idModulo; let i = $index) {
            <li class="bg-surface-low rounded-lg px-4 py-3">
              <div class="flex items-center justify-between gap-3 flex-wrap">
                <p class="font-semibold text-sm min-w-0 break-words">{{ i + 1 }}. {{ m.nombre }}</p>
                <div class="flex items-center gap-2">
                  <span class="px-3 py-1 rounded-full text-xs font-bold" [class]="badge(m.estado)">{{ LABEL[m.estado] }}</span>
                  @if (puedeEditar && editando() !== m.idModulo) {
                    <button type="button" (click)="editar(m)" [attr.aria-label]="'Registrar avance de ' + m.nombre"
                      class="text-xs font-semibold text-primary hover:underline flex items-center gap-1">
                      <span class="material-symbols-outlined text-[16px]">edit</span> Registrar
                    </button>
                  }
                </div>
              </div>
              @if (editando() === m.idModulo) {
                <form (ngSubmit)="guardar(m)" class="grid sm:grid-cols-2 gap-3 mt-3">
                  <label class="block text-xs font-semibold">Estado
                    <select name="estado" [(ngModel)]="form.estado" class="campo mt-1 font-normal">
                      @for (e of estados; track e) { <option [value]="e">{{ LABEL[e] }}</option> }
                    </select>
                  </label>
                  @if (form.estado !== 'SIN_INFORMACION') {
                    <label class="block text-xs font-semibold">Nota (0 a 100)
                      <input name="nota" type="number" min="0" max="100" step="0.01" [(ngModel)]="form.nota" class="campo mt-1 font-normal" />
                    </label>
                    <label class="block text-xs font-semibold sm:col-span-2">Evidencia u observación
                      <input name="evidencia" maxlength="500" [(ngModel)]="form.evidencia" class="campo mt-1 font-normal" placeholder="Ej: Acta de notas N.º 12" />
                    </label>
                  } @else if (m.nota !== null || m.evidencia) {
                    <p class="text-xs text-error self-end">Se borrarán la nota y la evidencia de este módulo.</p>
                  }
                  @if (aviso()) { <p role="alert" class="sm:col-span-2 text-sm text-error font-semibold">{{ aviso() }}</p> }
                  <div class="sm:col-span-2 flex justify-end gap-2">
                    <button type="button" (click)="editando.set(null)" class="px-3 py-1.5 rounded-lg text-sm font-semibold text-on-surface-variant hover:bg-surface-high transition-colors">Cancelar</button>
                    <button type="submit" [disabled]="guardando()" class="px-3 py-1.5 rounded-lg text-sm font-bold text-white bg-primary hover:bg-primary-dark transition-colors disabled:opacity-50">Guardar</button>
                  </div>
                </form>
              } @else {
                @if (m.nota !== null) { <p class="text-sm mt-1">Nota: {{ m.nota }}</p> }
                @if (m.evidencia) { <p class="text-sm mt-1 break-words">{{ m.evidencia }}</p> }
                @if (m.fecha) { <p class="text-xs text-on-surface-variant mt-1">{{ m.fecha | date:'dd/MM/yyyy HH:mm' }} · {{ m.responsable || 'Sistema' }}</p> }
              }
            </li>
          }
        </ol>
      }
    } @else {
      <p class="text-sm text-on-surface-variant">Cargando avance...</p>
    }
  `,
  styles: [ESTILOS_CAMPO],
})
export class SeguimientoModulosComponent implements OnChanges {
  @Input({ required: true }) idPostulacion!: number;
  @Input() puedeEditar = false;
  /** Avisa que se guardó un avance, para refrescar lo que dependa de él. */
  registrado = output<void>();

  LABEL = LABEL_MODULO;
  estados: EstadoModulo[] = ['SIN_INFORMACION', 'EN_CURSO', 'APROBADO', 'REPROBADO'];
  badge = badgeModulo;

  seguimiento = signal<SeguimientoResponse | null>(null);
  error = signal(false);
  editando = signal<number | null>(null);
  guardando = signal(false);
  aviso = signal('');
  form: AvanceModuloRequest = { estado: 'EN_CURSO', nota: null, evidencia: null };
  private pedido?: Subscription;

  constructor(private seguimientoService: SeguimientoService, private toast: ToastService) {}

  ngOnChanges(): void {
    this.pedido?.unsubscribe();
    this.seguimiento.set(null);
    this.error.set(false);
    this.editando.set(null);
    this.pedido = this.seguimientoService.obtener(this.idPostulacion).subscribe({
      next: (s) => this.seguimiento.set(s),
      error: () => this.error.set(true),
    });
  }

  editar(m: AvanceModuloResponse): void {
    this.form = { estado: m.estado === 'SIN_INFORMACION' ? 'EN_CURSO' : m.estado, nota: m.nota, evidencia: m.evidencia };
    this.aviso.set('');
    this.editando.set(m.idModulo);
  }

  guardar(m: AvanceModuloResponse): void {
    if (this.guardando()) return;
    const vacio = this.form.estado === 'SIN_INFORMACION';
    const nota = vacio ? null : this.form.nota;
    const evidencia = vacio ? null : this.form.evidencia?.trim() || null;
    this.aviso.set(this.problema(nota, evidencia));
    if (this.aviso()) return;

    this.guardando.set(true);
    this.seguimientoService.registrar(this.idPostulacion, m.idModulo, { estado: this.form.estado, nota, evidencia }).subscribe({
      next: (s) => { this.guardando.set(false); this.seguimiento.set(s); this.editando.set(null); this.registrado.emit(); this.toast.notificar('Avance registrado', false); },
      error: (err) => { this.guardando.set(false); this.aviso.set(err.mensaje || 'No se pudo registrar el avance'); },
    });
  }

  private problema(nota: number | null, evidencia: string | null): string {
    if (nota !== null && (nota < 0 || nota > 100)) return 'La nota debe estar entre 0 y 100';
    const esResultado = this.form.estado === 'APROBADO' || this.form.estado === 'REPROBADO';
    return esResultado && nota === null && !evidencia ? 'Para aprobar o reprobar escribe una nota o una evidencia' : '';
  }
}
