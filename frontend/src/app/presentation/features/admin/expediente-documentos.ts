import { DatePipe } from '@angular/common';
import { Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../application/services/auth.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { AccesoDocumento, DatosDocumento, DocumentoResponse, DocumentoVersion } from '../../../domain/models/documento.model';
import { EstadoPostulacion } from '../../../domain/models/postulacion.model';
import { ToastService } from '../../shared/services/toast.service';
import { abrirBlob, abrirEnlace, esEnlaceWeb } from '../../shared/utils/abrir-documento';
import { descargarBlob } from '../../shared/utils/descargar-archivo';
import { hoy, labelCategoria } from '../../shared/utils/documentos';
import { badgeDocumento, labelDocumento } from '../../shared/utils/estado-colores';

/** Documentos de una postulación para quien los revisa: aprobar, observar con un motivo y consultar cada versión. */
@Component({
  selector: 'app-expediente-documentos',
  imports: [DatePipe, FormsModule],
  template: `
    <div class="space-y-2">
      @for (d of documentos(); track d.id) {
        <div class="bg-surface-low rounded-lg px-4 py-3">
          <div class="flex items-center justify-between gap-3 flex-wrap">
            <div class="min-w-0">
              <p class="font-semibold text-sm break-words">{{ d.nombreReqDocumento }}</p>
              <p class="text-xs text-on-surface-variant">{{ d.tipo === 'ENLACE' ? 'Enlace' : 'Archivo' }} · versión {{ actual(d).numero }} · {{ actual(d).fechaCarga | date:'dd/MM/yyyy' }} · {{ labelCategoria(d.categoria) }}</p>
              <p class="text-xs text-on-surface-variant break-words">
                Emisor: {{ actual(d).emisor || 'sin dato' }} · Emitido: {{ (actual(d).fechaEmision | date:'dd/MM/yyyy') || 'sin dato' }}
                @if (puedeRevisar() && corrigiendo() !== d.id) {
                  <button type="button" (click)="empezarCorreccion(d)" class="ml-1 font-semibold text-primary hover:underline">Corregir datos</button>
                }
              </p>
            </div>
            <div class="flex items-center gap-2 flex-wrap">
              <button type="button" (click)="ver(d, actual(d))" class="text-xs font-semibold text-primary hover:underline flex items-center gap-1">
                <span class="material-symbols-outlined text-[16px]">visibility</span> Ver
              </button>
              @if (d.tipo !== 'ENLACE') {
                <button type="button" (click)="descargar(d, actual(d))" class="text-xs font-semibold text-primary hover:underline flex items-center gap-1">
                  <span class="material-symbols-outlined text-[16px]">download</span> Descargar
                </button>
              }
              <span class="px-3 py-1 rounded-full text-xs font-bold" [class]="badge(d.estado)">{{ label(d.estado) }}</span>
              @if (puedeRevisar() && d.estado === 'PENDIENTE') {
                <button type="button" (click)="aprobar(d)" [disabled]="guardando()"
                  class="px-3 py-1 rounded-lg text-xs font-bold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50">Aprobar</button>
              }
              @if (puedeRevisar() && enTramite() && d.estado !== 'OBSERVADO' && observando() !== d.id) {
                <button type="button" (click)="empezarObservacion(d)" [disabled]="guardando()"
                  class="px-3 py-1 rounded-lg text-xs font-bold border border-error text-error hover:bg-error-container transition-colors disabled:opacity-50">Observar</button>
              }
            </div>
          </div>

          @if (d.motivo) {
            <p class="mt-3 p-3 rounded-lg bg-error-container text-on-error-container text-sm break-words whitespace-pre-line"><b>Observación:</b> {{ d.motivo }}</p>
          }

          @if (corrigiendo() === d.id) {
            <div class="mt-3 flex items-end gap-2 flex-wrap">
              <label class="text-xs font-semibold">Emisor
                <input [(ngModel)]="datos.emisor" maxlength="150" class="block mt-1 w-64 max-w-full px-3 py-1.5 rounded-lg border border-outline-variant text-sm font-normal outline-none focus:border-primary" />
              </label>
              <label class="text-xs font-semibold">Fecha de emisión
                <input type="date" [(ngModel)]="datos.fechaEmision" [max]="hoy" class="block mt-1 px-3 py-1.5 rounded-lg border border-outline-variant text-sm font-normal outline-none focus:border-primary" />
              </label>
              <button type="button" (click)="corregir(d)" [disabled]="guardando()" class="px-3 py-1.5 rounded-lg text-xs font-bold bg-primary text-white disabled:opacity-50">Guardar datos</button>
              <button type="button" (click)="corrigiendo.set(null)" class="px-3 py-1.5 rounded-lg text-xs font-semibold text-on-surface-variant hover:bg-surface-high">Cancelar</button>
            </div>
          }

          @if (observando() === d.id) {
            <div class="mt-3">
              <label class="text-xs font-semibold" [attr.for]="'motivo-' + d.id">¿Qué debe corregir el postulante?</label>
              <textarea [id]="'motivo-' + d.id" [(ngModel)]="motivo" maxlength="500" rows="3"
                class="w-full mt-1 px-3 py-2 rounded-lg border border-outline-variant text-sm outline-none focus:border-primary"></textarea>
              <p class="text-xs text-on-surface-variant">Se le enviará por correo. Mientras no lo corrija, si es obligatorio, la postulación queda INCOMPLETA.</p>
              <div class="flex justify-end gap-2 mt-2">
                <button type="button" (click)="observando.set(null)" class="px-3 py-1.5 rounded-lg text-xs font-semibold text-on-surface-variant hover:bg-surface-high">Cancelar</button>
                <button type="button" (click)="observar(d)" [disabled]="guardando() || !motivo.trim()"
                  class="px-3 py-1.5 rounded-lg text-xs font-bold bg-error text-white disabled:opacity-50">Enviar observación</button>
              </div>
            </div>
          }

          <details class="mt-2">
            <summary class="text-xs font-semibold text-on-surface-variant cursor-pointer">Historial de versiones ({{ d.versiones.length }})</summary>
            <ol class="mt-2 space-y-2">
              @for (v of d.versiones; track v.numero) {
                <li class="bg-white rounded-lg px-3 py-2 text-xs">
                  <div class="flex items-center justify-between gap-2 flex-wrap">
                    <p><b>Versión {{ v.numero }}</b> · {{ v.fechaCarga | date:'dd/MM/yyyy HH:mm' }} · {{ v.nombreAutor || 'autor no registrado' }}</p>
                    <div class="flex items-center gap-2">
                      <button type="button" (click)="ver(d, v)" [attr.aria-label]="'Ver versión ' + v.numero" class="font-semibold text-primary hover:underline">Ver</button>
                      @if (v.tipo !== 'ENLACE') {
                        <button type="button" (click)="descargar(d, v)" [attr.aria-label]="'Descargar versión ' + v.numero" class="font-semibold text-primary hover:underline">Descargar</button>
                      }
                      <span class="px-2 py-0.5 rounded-full font-bold" [class]="badge(v.estado)">{{ label(v.estado) }}</span>
                    </div>
                  </div>
                  @if (v.fechaRevision) {
                    <p class="text-on-surface-variant mt-1">Revisado el {{ v.fechaRevision | date:'dd/MM/yyyy HH:mm' }}{{ v.nombreRevisor ? ' por ' + v.nombreRevisor : '' }}</p>
                  }
                  @if (v.motivo) { <p class="mt-1 break-words whitespace-pre-line">{{ v.motivo }}</p> }
                </li>
              }
            </ol>
          </details>
          @if (esAdmin()) {
            <details class="mt-2" (toggle)="cargarAccesos(d, $event)">
              <summary class="text-xs font-semibold text-on-surface-variant cursor-pointer">Quién lo consultó o descargó</summary>
              <ul class="mt-2 space-y-1 text-xs">
                @for (a of accesos()[d.id]; track $index) {
                  <li>{{ a.fecha | date:'dd/MM/yyyy HH:mm' }} · {{ a.nombreUsuario || 'usuario no registrado' }} · {{ a.accion === 'DESCARGA' ? 'descargó' : 'consultó' }} la versión {{ a.numeroVersion }}</li>
                } @empty { <li class="text-on-surface-variant">{{ accesos()[d.id] ? 'Nadie todavía.' : 'Cargando...' }}</li> }
              </ul>
              @if (accesos()[d.id]?.length === 50) { <p class="text-xs text-on-surface-variant mt-1">Se muestran los 50 más recientes.</p> }
            </details>
          }
        </div>
      } @empty {
        <p class="text-sm text-on-surface-variant">Sin documentos cargados.</p>
      }
    </div>
  `,
})
export class ExpedienteDocumentosComponent {
  documentos = input.required<DocumentoResponse[]>();
  estadoPostulacion = input.required<EstadoPostulacion>();
  /** El documento ya revisado; la postulación pudo cambiar de estado. */
  revisado = output<DocumentoResponse>();

  observando = signal<number | null>(null);
  guardando = signal(false);
  motivo = '';
  corrigiendo = signal<number | null>(null);
  datos: DatosDocumento = { emisor: null, fechaEmision: null };
  accesos = signal<Record<number, AccesoDocumento[]>>({});
  hoy = hoy();

  // Mismas reglas que exige el servidor.
  puedeRevisar = computed(() => this.auth.tienePermiso('POSTULANTES_EDITAR'));
  esAdmin = computed(() => this.auth.esAdmin());
  enTramite = computed(() => this.estadoPostulacion() === 'INCOMPLETA' || this.estadoPostulacion() === 'PENDIENTE');

  badge = badgeDocumento;
  label = labelDocumento;
  labelCategoria = labelCategoria;

  constructor(private documentoService: DocumentoService, private auth: AuthService, private toast: ToastService) {}

  actual(d: DocumentoResponse): DocumentoVersion {
    return d.versiones[d.versiones.length - 1];
  }

  empezarObservacion(d: DocumentoResponse): void {
    this.motivo = '';
    this.observando.set(d.id);
  }

  empezarCorreccion(d: DocumentoResponse): void {
    const { emisor, fechaEmision } = this.actual(d);
    this.datos = { emisor, fechaEmision };
    this.corrigiendo.set(d.id);
  }

  corregir(d: DocumentoResponse): void {
    this.guardando.set(true);
    this.documentoService.actualizarDatos(d.id, { emisor: this.datos.emisor, fechaEmision: this.datos.fechaEmision || null }).subscribe({
      next: (actualizado) => { this.corrigiendo.set(null); this.terminar(actualizado, 'Datos del documento corregidos'); },
      error: (err) => this.fallar(err.mensaje || 'No se pudieron corregir los datos'),
    });
  }

  // Se piden cada vez que se despliega: pudo haber accesos nuevos.
  cargarAccesos(d: DocumentoResponse, evento: Event): void {
    if (!(evento.target as HTMLDetailsElement).open) return;
    this.documentoService.listarAccesos(d.id).subscribe({
      next: (lista) => this.accesos.update(a => ({ ...a, [d.id]: lista })),
      error: () => this.toast.notificar('No se pudo cargar quién consultó el documento.', true),
    });
  }

  aprobar(d: DocumentoResponse): void {
    this.guardando.set(true);
    this.documentoService.aprobar(d.id).subscribe({
      next: (actualizado) => this.terminar(actualizado, 'Documento aprobado'),
      error: (err) => this.fallar(err.mensaje || 'No se pudo aprobar el documento'),
    });
  }

  observar(d: DocumentoResponse): void {
    this.guardando.set(true);
    this.documentoService.observar(d.id, this.motivo.trim()).subscribe({
      next: (actualizado) => { this.observando.set(null); this.terminar(actualizado, 'Documento observado. Se avisará al postulante por correo'); },
      error: (err) => this.fallar(err.mensaje || 'No se pudo observar el documento'),
    });
  }

  ver(d: DocumentoResponse, v: DocumentoVersion): void {
    if (v.tipo === 'ENLACE') {
      if (!esEnlaceWeb(v.enlace)) { this.toast.notificar('El enlace no es una dirección web válida.', true); return; }
      this.documentoService.registrarConsultaDeEnlace(d.id, v.numero).subscribe({
        next: () => abrirEnlace(v.enlace!),
        error: () => this.toast.notificar('No se pudo abrir el enlace.', true),
      });
      return;
    }
    this.documentoService.obtenerArchivo(d.id, 'CONSULTA', v.numero).subscribe({
      next: abrirBlob,
      error: () => this.toast.notificar('No se pudo abrir el archivo.', true),
    });
  }

  // A diferencia de "Ver" (abre en pestaña nueva), fuerza la descarga con el nombre original.
  descargar(d: DocumentoResponse, v: DocumentoVersion): void {
    this.documentoService.obtenerArchivo(d.id, 'DESCARGA', v.numero).subscribe({
      next: (blob) => descargarBlob(blob, v.nombreArchivo ?? d.nombreReqDocumento),
      error: () => this.toast.notificar('No se pudo descargar el archivo.', true),
    });
  }

  private terminar(actualizado: DocumentoResponse, mensaje: string): void {
    this.guardando.set(false);
    this.toast.notificar(mensaje, false);
    this.revisado.emit(actualizado);
  }

  private fallar(mensaje: string): void {
    this.guardando.set(false);
    this.toast.notificar(mensaje, true);
  }
}
