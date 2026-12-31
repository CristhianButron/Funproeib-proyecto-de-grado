import { DatePipe } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { DocumentoService } from '../../../application/services/documento.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { DocumentoEncontrado, DocumentoVersion, EstadoDocumento, FiltroDocumentos } from '../../../domain/models/documento.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { PageResponse } from '../../../domain/models/usuario.model';
import { ToastService } from '../../shared/services/toast.service';
import { abrirBlob, abrirEnlace, esEnlaceWeb } from '../../shared/utils/abrir-documento';
import { descargarBlob } from '../../shared/utils/descargar-archivo';
import { CATEGORIAS, FORMATOS, labelCategoria } from '../../shared/utils/documentos';
import { badgeDocumento, labelDocumento } from '../../shared/utils/estado-colores';
import { HistorialVersionesComponent } from './historial-versiones';
import { ESTILOS_CAMPO } from './programa-form/estilos-campo';

/** Buscador de documentos de todas las postulaciones que puede ver quien lo usa (el servidor limita los programas). */
@Component({
  selector: 'app-documentos',
  imports: [DatePipe, FormsModule, RouterLink, HistorialVersionesComponent],
  template: `
  <div>
    <div class="mb-6">
      <h1 class="text-3xl font-extrabold text-tinta">Documentos</h1>
      <p class="text-on-surface-variant">Encuentra un documento sin abrir cada postulación. Haz clic en uno para ver el historial de sus versiones.</p>
    </div>

    <form (ngSubmit)="buscar()" class="bg-white rounded-xl shadow-card border border-outline-variant p-5 mb-5">
      <label class="text-xs font-semibold">Postulante, CI, documento o emisor
        <input name="texto" [(ngModel)]="filtro.texto" maxlength="100" class="campo mt-1 font-normal" placeholder="Ej.: título Ana Quispe" />
      </label>
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3 mt-3">
        <label class="text-xs font-semibold">Programa
          <select name="idPrograma" [(ngModel)]="filtro.idPrograma" class="campo mt-1 font-normal">
            <option [ngValue]="undefined">Todos</option>
            @for (p of programas(); track p.id) { <option [ngValue]="p.id">{{ p.nombre }}{{ p.edicion ? ' · ' + p.edicion : '' }}</option> }
          </select>
        </label>
        <label class="text-xs font-semibold">Categoría
          <select name="categoria" [(ngModel)]="filtro.categoria" class="campo mt-1 font-normal">
            <option [ngValue]="undefined">Todas</option>
            @for (c of CATEGORIAS; track c.valor) { <option [ngValue]="c.valor">{{ c.label }}</option> }
          </select>
        </label>
        <label class="text-xs font-semibold">Formato
          <select name="formato" [(ngModel)]="filtro.formato" class="campo mt-1 font-normal">
            <option [ngValue]="undefined">Todos</option>
            @for (f of FORMATOS; track f.valor) { <option [ngValue]="f.valor">{{ f.label }}</option> }
          </select>
        </label>
        <label class="text-xs font-semibold">Estado
          <select name="estado" [(ngModel)]="filtro.estado" class="campo mt-1 font-normal">
            <option [ngValue]="undefined">Todos</option>
            @for (e of ESTADOS; track e) { <option [ngValue]="e">{{ label(e) }}</option> }
          </select>
        </label>
        <label class="text-xs font-semibold">Cargado desde
          <input type="date" name="desde" [(ngModel)]="filtro.fechaDesde" class="campo mt-1 font-normal" />
        </label>
        <label class="text-xs font-semibold">Cargado hasta
          <input type="date" name="hasta" [(ngModel)]="filtro.fechaHasta" class="campo mt-1 font-normal" />
        </label>
      </div>
      <div class="flex justify-end gap-2 mt-4">
        <button type="button" (click)="limpiar()" class="px-4 py-2 rounded-lg text-sm font-semibold text-on-surface-variant hover:bg-surface-high">Limpiar</button>
        <button type="submit" class="px-5 py-2 rounded-lg text-sm font-bold bg-primary text-white hover:bg-primary-dark transition-colors">Buscar</button>
      </div>
    </form>

    <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden" [attr.aria-busy]="cargando()">
      @if (error(); as e) {
        <p class="p-6 text-error" role="alert">{{ e }}</p>
      } @else if (pagina(); as p) {
        <p class="px-6 py-3 text-sm text-on-surface-variant border-b border-outline-variant" role="status">
          {{ cargando() ? 'Buscando...' : p.totalElementos === 1 ? '1 documento' : p.totalElementos + ' documentos' }}
        </p>
        <ul class="divide-y divide-outline-variant">
          @for (d of p.contenido; track d.id) {
            <li class="px-6 py-4">
             <div class="flex items-start justify-between gap-4 flex-wrap">
              <div class="min-w-0 flex-1 basis-72">
                <button type="button" (click)="alternarHistorial(d)" [attr.aria-expanded]="abierto() === d.id" [attr.aria-controls]="'historial-' + d.id"
                  class="flex items-start gap-1 text-left font-semibold text-sm hover:text-primary">
                  <span class="material-symbols-outlined text-[20px] shrink-0" aria-hidden="true">{{ abierto() === d.id ? 'expand_less' : 'expand_more' }}</span>
                  <span class="min-w-0 break-words">{{ d.nombreDocumento }} · {{ d.nombrePostulante }}</span>
                </button>
                <p class="text-xs text-on-surface-variant mt-0.5 break-words">CI {{ d.ci }} · {{ d.nombrePrograma }}{{ d.edicion ? ' · ' + d.edicion : '' }}</p>
                <p class="text-xs text-on-surface-variant mt-0.5 break-words">
                  Versión {{ d.numeroVersion }} · {{ labelCategoria(d.categoria) }} · Cargado {{ d.fechaCarga | date:'dd/MM/yyyy' }}
                  @if (d.emisor) { · {{ d.emisor }} }
                  @if (d.fechaEmision) { · Emitido {{ d.fechaEmision | date:'dd/MM/yyyy' }} }
                </p>
              </div>
              <div class="flex items-center gap-3 flex-wrap text-xs font-semibold text-primary">
                <span class="px-3 py-1 etiqueta" [class]="badge(d.estado)">{{ label(d.estado) }}</span>
                <button type="button" (click)="ver(d)" [attr.aria-label]="'Ver ' + d.nombreDocumento + ' de ' + d.nombrePostulante" class="hover:underline">Ver</button>
                @if (d.tipo !== 'ENLACE') {
                  <button type="button" (click)="descargar(d)" [attr.aria-label]="'Descargar ' + d.nombreDocumento + ' de ' + d.nombrePostulante" class="hover:underline">Descargar</button>
                }
                <a [routerLink]="['../postulaciones', d.idPostulacion]" class="hover:underline">Ficha</a>
              </div>
             </div>
             @if (abierto() === d.id) {
               <div [id]="'historial-' + d.id" class="mt-3 bg-surface-low rounded-lg p-3">
                 <p class="text-xs font-semibold text-on-surface-variant mb-2">Historial de versiones</p>
                 @if (historial(); as versiones) {
                   <app-historial-versiones [versiones]="versiones" (ver)="ver(d, $event)" (descargar)="descargar(d, $event)" />
                 } @else {
                   <p class="text-xs text-on-surface-variant" role="status">Cargando...</p>
                 }
               </div>
             }
            </li>
          } @empty {
            <li class="px-6 py-10 text-center text-on-surface-variant">Ningún documento coincide con la búsqueda.</li>
          }
        </ul>
        @if (p.totalPaginas > 1) {
          <div class="flex items-center justify-between px-6 py-3 border-t border-outline-variant text-sm">
            <button type="button" (click)="cargar(p.pagina - 1)" [disabled]="cargando() || p.pagina === 0" class="font-semibold text-primary disabled:opacity-40">Anterior</button>
            <span>Página {{ p.pagina + 1 }} de {{ p.totalPaginas }}</span>
            <button type="button" (click)="cargar(p.pagina + 1)" [disabled]="cargando() || p.pagina + 1 >= p.totalPaginas" class="font-semibold text-primary disabled:opacity-40">Siguiente</button>
          </div>
        }
      } @else {
        <p class="p-6 text-on-surface-variant">Cargando...</p>
      }
    </div>
  </div>
  `,
  styles: [ESTILOS_CAMPO],
})
export class DocumentosComponent implements OnInit {
  CATEGORIAS = CATEGORIAS;
  FORMATOS = FORMATOS;
  ESTADOS: EstadoDocumento[] = ['PENDIENTE', 'OBSERVADO', 'APROBADO'];
  badge = badgeDocumento;
  label = labelDocumento;
  labelCategoria = labelCategoria;

  programas = signal<ProgramaResponse[]>([]);
  pagina = signal<PageResponse<DocumentoEncontrado> | null>(null);
  cargando = signal(false);
  error = signal<string | null>(null);
  filtro: FiltroDocumentos = {};
  // Lo último que se buscó: al cambiar de página no debe contar lo que se esté escribiendo sin haber pulsado Buscar.
  private aplicado: FiltroDocumentos = {};
  private pedido?: Subscription;
  /** El documento con el historial desplegado. */
  abierto = signal<number | null>(null);
  historial = signal<DocumentoVersion[] | null>(null);
  private pedidoHistorial?: Subscription;

  constructor(private documentoService: DocumentoService, private programaService: ProgramaService, private toast: ToastService,
    private route: ActivatedRoute) {}

  ngOnInit(): void {
    this.programaService.listarTodos().subscribe(p => this.programas.set(p));
    // Desde el inicio se llega con el estado ya elegido (?estado=PENDIENTE).
    const estado = this.ESTADOS.find(e => e === this.route.snapshot.queryParamMap.get('estado'));
    if (estado) this.filtro = { estado };
    this.buscar();
  }

  buscar(): void {
    this.aplicado = { ...this.filtro };
    this.cargar(0);
  }

  limpiar(): void {
    this.filtro = {};
    this.buscar();
  }

  cargar(numero: number): void {
    this.pedido?.unsubscribe();
    this.cerrarHistorial();
    this.cargando.set(true);
    this.error.set(null);
    this.pedido = this.documentoService.buscar(this.aplicado, numero, 20).subscribe({
      next: (p) => { this.cargando.set(false); this.pagina.set(p); },
      error: (err) => { this.cargando.set(false); this.error.set(err.mensaje || 'No se pudo buscar.'); },
    });
  }

  // Se pide al desplegarlo, para no traer el historial de toda la página.
  alternarHistorial(d: DocumentoEncontrado): void {
    const cerrar = this.abierto() === d.id;
    this.cerrarHistorial();
    if (cerrar) return;
    this.abierto.set(d.id);
    this.pedidoHistorial = this.documentoService.listarPorPostulacion(d.idPostulacion).subscribe({
      next: (docs) => this.historial.set(docs.find(x => x.id === d.id)?.versiones ?? []),
      error: () => { this.cerrarHistorial(); this.toast.notificar('No se pudo cargar el historial.', true); },
    });
  }

  private cerrarHistorial(): void {
    this.pedidoHistorial?.unsubscribe();
    this.abierto.set(null);
    this.historial.set(null);
  }

  /** Sin versión, la actual. */
  ver(d: DocumentoEncontrado, v?: DocumentoVersion): void {
    if ((v ?? d).tipo === 'ENLACE') {
      const enlace = (v ?? d).enlace;
      if (!esEnlaceWeb(enlace)) { this.toast.notificar('El enlace no es una dirección web válida.', true); return; }
      this.documentoService.registrarConsultaDeEnlace(d.id, v?.numero).subscribe({
        next: () => abrirEnlace(enlace!),
        error: () => this.toast.notificar('No se pudo abrir el enlace.', true),
      });
      return;
    }
    this.documentoService.obtenerArchivo(d.id, 'CONSULTA', v?.numero).subscribe({
      next: abrirBlob,
      error: () => this.toast.notificar('No se pudo abrir el archivo.', true),
    });
  }

  descargar(d: DocumentoEncontrado, v?: DocumentoVersion): void {
    this.documentoService.obtenerArchivo(d.id, 'DESCARGA', v?.numero).subscribe({
      next: (blob) => descargarBlob(blob, (v ?? d).nombreArchivo ?? d.nombreDocumento),
      error: () => this.toast.notificar('No se pudo descargar el archivo.', true),
    });
  }
}
