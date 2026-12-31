import { Component, OnInit, computed, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ReqDocumentoService } from '../../../../application/services/reqdoc.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';
import { CategoriaDocumento, ReqDocumentoResponse, TipoDocumento } from '../../../../domain/models/documento.model';
import { CATEGORIAS, labelCategoria } from '../../../shared/utils/documentos';
import { SeccionEncabezadoComponent } from './seccion-encabezado';
import { ESTILOS_CAMPO } from './estilos-campo';

@Component({
  selector: 'app-programa-requisitos',
  imports: [FormsModule, SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado titulo="Documentos">Los archivos que cada postulante debe subir. También aparecen como requisitos en la convocatoria. Si no necesitas ninguno, continúa.</app-seccion-encabezado>
    <div class="space-y-2 my-6 max-w-2xl">
      @for (r of requisitos(); track r.id) {
        <div class="rounded-xl border border-outline-variant px-5 py-3">
          @if (editandoReqId() === r.id) {
            <input [(ngModel)]="edicionReq.nombreDocumento" class="campo mb-2" placeholder="Nombre del documento" />
            <input [(ngModel)]="edicionReq.descripcion" class="campo mb-2" placeholder="Descripción (opcional)" />
            <div class="grid grid-cols-2 gap-2 mb-3">
              <select [(ngModel)]="edicionReq.tipoPermitido" class="campo">
                <option value="PDF">Archivo PDF</option>
                <option value="WORD">Archivo Word</option>
                <option value="PNG">Imagen PNG</option>
                <option value="ENLACE">Enlace</option>
              </select>
              <select [(ngModel)]="edicionReq.obligatorio" class="campo"><option [ngValue]="true">Obligatorio</option><option [ngValue]="false">Opcional</option></select>
              <select [(ngModel)]="edicionReq.categoria" class="campo col-span-2" aria-label="Categoría">
                <option [ngValue]="null">Categoría: sin clasificar</option>
                @for (c of CATEGORIAS; track c.valor) { <option [ngValue]="c.valor">{{ c.label }}</option> }
              </select>
            </div>
            <div class="flex gap-2">
              <button (click)="guardarEdicionReq(r)" [disabled]="guardandoReq()" class="px-3 py-1.5 rounded-lg bg-primary text-white text-xs font-bold hover:bg-primary-dark transition-colors">Guardar</button>
              <button (click)="cancelarEdicionReq()" class="px-3 py-1.5 rounded-lg text-on-surface-variant hover:bg-surface-high text-xs font-semibold">Cancelar</button>
            </div>
          } @else {
            <div class="flex items-center justify-between gap-2">
              <div class="min-w-0">
                <div class="flex items-center gap-2">
                  <p class="font-semibold text-sm text-on-surface">{{ r.nombreDocumento }}</p>
                  <span class="px-2 py-0.5 etiqueta" [class]="r.obligatorio ? 'bg-primary-fixed text-primary' : 'bg-surface-high text-on-surface-variant'">{{ r.obligatorio ? 'Obligatorio' : 'Opcional' }}</span>
                </div>
                <p class="text-xs text-on-surface-variant mt-1">{{ r.descripcion }} · {{ labelTipoPermitido(r.tipoPermitido) }} · {{ labelCategoria(r.categoria) }}</p>
              </div>
              <div class="flex items-center gap-1 shrink-0">
                <button (click)="iniciarEdicionReq(r)" class="px-2.5 py-1.5 rounded-lg text-primary hover:bg-primary-fixed text-xs font-semibold transition-colors">Editar</button>
                <button (click)="eliminarReq(r)" class="p-1.5 rounded-lg text-error hover:bg-error-container transition-colors" title="Eliminar requisito" aria-label="Eliminar requisito">
                  <span class="material-symbols-outlined text-[18px]">delete</span>
                </button>
              </div>
            </div>
          }
        </div>
      } @empty { <p class="text-sm text-on-surface-variant italic">Todavía no pides ningún documento.</p> }
    </div>
    @if (sugerencias().length > 0) {
      <p class="mt-6 mb-2 text-sm text-on-surface-variant">Se suelen pedir. Elige uno para completarlo abajo:</p>
      <div class="flex flex-wrap gap-2 mb-4">
        @for (s of sugerencias(); track s.nombreDocumento) {
          <button type="button" (click)="usarSugerencia(s)" class="px-3 py-1.5 rounded-lg border border-outline-variant text-sm font-semibold text-primary hover:bg-primary-fixed transition-colors text-left">{{ s.nombreDocumento }}</button>
        }
      </div>
    }
    <div class="grid grid-cols-2 gap-3 bg-surface rounded-xl border border-outline-variant p-4 max-w-2xl">
      <input [(ngModel)]="nuevoReq.nombreDocumento" class="campo col-span-2" placeholder="Nombre del documento (ej: Hoja de vida)" />
      <input [(ngModel)]="nuevoReq.descripcion" class="campo col-span-2" placeholder="Descripción (opcional)" />
      <select [(ngModel)]="nuevoReq.tipoPermitido" class="campo">
        <option value="PDF">Archivo PDF</option>
        <option value="WORD">Archivo Word</option>
        <option value="PNG">Imagen PNG</option>
        <option value="ENLACE">Enlace</option>
      </select>
      <select [(ngModel)]="nuevoReq.obligatorio" class="campo"><option [ngValue]="true">Obligatorio</option><option [ngValue]="false">Opcional</option></select>
      <select [(ngModel)]="nuevoReq.categoria" class="campo col-span-2" aria-label="Categoría">
        <option [ngValue]="null">Categoría: sin clasificar</option>
        @for (c of CATEGORIAS; track c.valor) { <option [ngValue]="c.valor">{{ c.label }}</option> }
      </select>
      <button (click)="agregarReq()" class="col-span-2 py-2.5 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors text-sm flex items-center justify-center gap-1">
        <span class="material-symbols-outlined text-[18px]">add</span> Agregar requisito
      </button>
    </div>
  </section>
  `,
  styles: [ESTILOS_CAMPO],
})
export class ProgramaRequisitosComponent implements OnInit {
  idPrograma = input.required<number>();
  CATEGORIAS = CATEGORIAS;
  labelCategoria = labelCategoria;
  requisitos = signal<ReqDocumentoResponse[]>([]);
  nuevoReq: { nombreDocumento: string; descripcion: string; tipoPermitido: TipoDocumento; obligatorio: boolean; categoria: CategoriaDocumento | null } =
    { nombreDocumento: '', descripcion: '', tipoPermitido: 'PDF', obligatorio: true, categoria: null };
  private frecuentes: { nombreDocumento: string; descripcion: string; tipoPermitido: TipoDocumento; obligatorio: boolean; categoria: CategoriaDocumento | null }[] = [
    { nombreDocumento: 'Hoja de vida', descripcion: 'Actualizada, con formación y experiencia', tipoPermitido: 'PDF', obligatorio: true, categoria: 'LABORAL' },
    { nombreDocumento: 'Título profesional', descripcion: 'Copia legible por ambos lados', tipoPermitido: 'PDF', obligatorio: true, categoria: 'ACADEMICO' },
    { nombreDocumento: 'Carta de motivación', descripcion: 'Una página como máximo', tipoPermitido: 'PDF', obligatorio: true, categoria: 'OTRO' },
    { nombreDocumento: 'Aval de tu organización', descripcion: 'Si postulas en su representación', tipoPermitido: 'PDF', obligatorio: false, categoria: 'RESPALDO_INSTITUCIONAL' },
  ];
  sugerencias = computed(() => this.frecuentes.filter(f => !this.requisitos().some(r => r.nombreDocumento.toLowerCase() === f.nombreDocumento.toLowerCase())));
  editandoReqId = signal<number | null>(null);
  edicionReq: { nombreDocumento: string; descripcion: string; tipoPermitido: TipoDocumento; obligatorio: boolean; categoria: CategoriaDocumento | null } =
    { nombreDocumento: '', descripcion: '', tipoPermitido: 'PDF', obligatorio: true, categoria: null };
  guardandoReq = signal(false);

  constructor(private reqDocService: ReqDocumentoService, private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  ngOnInit(): void {
    this.reqDocService.listarPorPrograma(this.idPrograma()).subscribe(r => this.requisitos.set(r));
  }

  labelTipoPermitido(tipo: TipoDocumento): string {
    const map: Record<TipoDocumento, string> = { PDF: 'Archivo PDF', WORD: 'Archivo Word', PNG: 'Imagen PNG', ENLACE: 'Enlace' };
    return map[tipo];
  }

  // Solo llena el formulario: se agrega cuando la persona lo revisa y confirma.
  usarSugerencia(s: { nombreDocumento: string; descripcion: string; tipoPermitido: TipoDocumento; obligatorio: boolean; categoria: CategoriaDocumento | null }): void {
    this.nuevoReq = { ...s };
  }

  agregarReq(): void {
    const idPrograma = this.idPrograma();
    if (!this.nuevoReq.nombreDocumento) return;
    this.reqDocService.crear({ idPrograma, ...this.nuevoReq }).subscribe({
      next: (r) => { this.requisitos.update(l => [...l, r]); this.nuevoReq = { nombreDocumento: '', descripcion: '', tipoPermitido: 'PDF', obligatorio: true, categoria: null }; this.toast.notificar('Requisito agregado', false); },
      error: (err) => this.toast.notificar(err.mensaje || 'Error al agregar requisito', true),
    });
  }

  iniciarEdicionReq(r: ReqDocumentoResponse): void {
    this.editandoReqId.set(r.id);
    this.edicionReq = { nombreDocumento: r.nombreDocumento, descripcion: r.descripcion ?? '', tipoPermitido: r.tipoPermitido, obligatorio: r.obligatorio, categoria: r.categoria };
  }

  cancelarEdicionReq(): void {
    this.editandoReqId.set(null);
  }

  guardarEdicionReq(r: ReqDocumentoResponse): void {
    if (!this.edicionReq.nombreDocumento.trim()) { this.toast.notificar('El nombre no puede quedar vacío', true); return; }
    this.guardandoReq.set(true);
    this.reqDocService.actualizar(r.id, { idPrograma: r.idPrograma, ...this.edicionReq }).subscribe({
      next: (actualizado) => {
        this.guardandoReq.set(false);
        this.requisitos.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
        this.editandoReqId.set(null);
        this.toast.notificar('Requisito actualizado', false);
      },
      error: (err) => { this.guardandoReq.set(false); this.toast.notificar(err.mensaje || 'Error al actualizar el requisito', true); },
    });
  }

  async eliminarReq(r: ReqDocumentoResponse): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Eliminar requisito',
      mensaje: `¿Eliminar el requisito "${r.nombreDocumento}"?`,
      textoConfirmar: 'Eliminar',
      peligroso: true,
    });
    if (!confirmado) return;

    this.reqDocService.eliminar(r.id).subscribe({
      next: () => { this.requisitos.update(l => l.filter(x => x.id !== r.id)); this.toast.notificar('Requisito eliminado', false); },
      error: (err) => this.toast.notificar(err.mensaje || 'No se pudo eliminar el requisito', true),
    });
  }
}
