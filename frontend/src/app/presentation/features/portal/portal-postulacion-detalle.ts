import { DatePipe } from '@angular/common';
import { Component, OnInit, Signal, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { ConfirmDialogService } from '../../shared/services/confirm-dialog.service';
import { ReqDocumentoService } from '../../../application/services/reqdoc.service';
import { PreguntaService, RespuestaService } from '../../../application/services/pregunta.service';
import { PostulacionResponse } from '../../../domain/models/postulacion.model';
import { DatosDocumento, DocumentoResponse, DocumentoVersion, ReqDocumentoResponse, TipoDocumento } from '../../../domain/models/documento.model';
import { PreguntaResponse, RespuestaResponse } from '../../../domain/models/pregunta.model';
import { ToastService } from '../../shared/services/toast.service';
import { abrirBlob, abrirEnlace, esEnlaceWeb } from '../../shared/utils/abrir-documento';
import { hoy } from '../../shared/utils/documentos';
import { badgeDocumento, badgePostulacion, labelDocumento } from '../../shared/utils/estado-colores';
import { errorDeRespuesta, preguntasQueAplican, respuestaLegible } from '../../../domain/rules/respuestas';
import { CampoRespuestaComponent } from './campo-respuesta';

type PasoPostulacion = 'documentos' | 'preguntas' | 'revision';

@Component({
  selector: 'app-portal-postulacion-detalle',
  imports: [DatePipe, FormsModule, RouterLink, CampoRespuestaComponent],
  template: `
  <div class="max-w-3xl mx-auto">
    <nav class="text-xs text-on-surface-variant mb-4 flex items-center gap-1">
      <a routerLink="/portal/mis-postulaciones" class="shrink-0 hover:underline hover:text-primary transition-colors">Mis postulaciones</a>
      <span class="material-symbols-outlined text-[14px]">chevron_right</span>
      <span class="font-semibold text-on-surface truncate">{{ postulacion()?.nombrePrograma || '...' }}</span>
    </nav>

    @if (cargando()) {
      <p class="text-on-surface-variant py-10 text-center">Cargando...</p>
    } @else if (postulacion(); as po) {
      <div class="flex items-baseline justify-between gap-3 flex-wrap">
        <h1 class="text-3xl font-semibold text-tinta">{{ po.nombrePrograma }}</h1>
        <span class="px-2 py-0.5 etiqueta" [class]="badge(po.estado)">{{ po.estado }}</span>
      </div>
      <p class="mt-1 mb-6 text-on-surface-variant">{{ queSigue() }}</p>

      @if (errorCarga()) {
        <p class="mb-6 p-4 rounded-lg bg-error-container text-on-error-container">No se pudo cargar toda tu postulación. Actualiza la página antes de continuar.</p>
      }

      <nav aria-label="Pasos de tu postulación" class="grid grid-cols-3 border border-outline-variant rounded-t-xl bg-white overflow-hidden divide-x divide-outline-variant">
        @for (p of pasos(); track p.id; let i = $index) {
          <button type="button" (click)="paso.set(p.id)" [attr.aria-current]="paso() === p.id ? 'step' : null"
            class="min-w-0 px-3 sm:px-5 py-3 text-left transition-colors"
            [class]="paso() === p.id ? 'shadow-[inset_0_-3px_0_#1d4e74]' : 'shadow-[inset_0_-1px_0_#d8dade] hover:bg-surface-low'">
            <span class="flex items-center gap-1.5 text-sm sm:text-base font-semibold" [class.text-primary]="paso() === p.id">
              @if (p.listo) { <span class="hidden sm:inline" aria-hidden="true"><span class="material-symbols-outlined text-[18px] text-secondary">check_circle</span></span> } @else { <span class="hidden sm:inline">{{ i + 1 }}.</span> }
              {{ p.titulo }}
            </span>
            <span class="block text-sm text-on-surface-variant">{{ p.detalle }}</span>
          </button>
        }
      </nav>
      <div class="bg-white rounded-b-xl border border-t-0 border-outline-variant">
        <div class="p-6 space-y-6">

          @if (paso() === 'documentos') {
          <div>
            <p class="mb-4 text-on-surface-variant">Sube cada archivo en el formato indicado. Puedes seguir otro día: lo que cargues queda guardado.</p>
            <div class="space-y-2">
              @for (req of requisitos(); track req.id) {
                <div class="bg-surface-low rounded-lg px-4 py-3">
                <div class="flex items-center justify-between gap-3 flex-wrap">
                  <div class="flex-1">
                    <p class="text-sm font-semibold">{{ req.nombreDocumento }}
                      <span class="text-xs ml-1" [class]="req.obligatorio ? 'text-primary' : 'text-on-surface-variant'">{{ req.obligatorio ? '(obligatorio)' : '(opcional)' }}</span>
                    </p>
                    <p class="text-xs text-on-surface-variant">{{ req.descripcion }} · {{ labelTipo(req.tipoPermitido) }}</p>
                  </div>
                  @if (docDe(req.id); as doc) {
                    <div class="flex items-center gap-2">
                      <span class="px-3 py-1 etiqueta" [class]="badgeDocumento(doc.estado)">{{ labelDocumento(doc.estado) }}</span>
                      <button type="button" (click)="verDocumento(doc)" class="text-xs font-semibold text-primary hover:underline flex items-center gap-1">
                        <span class="material-symbols-outlined text-[16px]">visibility</span> Ver
                      </button>
                      @if (doc.puedeQuitarse) {
                        <button type="button" (click)="quitarDocumento(doc)" class="text-xs font-semibold text-error hover:underline flex items-center gap-1">
                          <span class="material-symbols-outlined text-[16px]">delete</span> Quitar
                        </button>
                      }
                    </div>
                  } @else if (!esEditable()) {
                    <span class="text-xs text-error font-semibold">No cargado</span>
                  }
                </div>
                @if (docDe(req.id); as doc) {
                  @if (doc.motivo) {
                    <p class="mt-3 p-3 rounded-lg bg-error-container text-on-error-container text-sm break-words whitespace-pre-line"><b>Debes corregirlo:</b> {{ doc.motivo }}</p>
                  }
                }
                @if (esEditable() && admiteEntrega(req.id)) {
                  <div class="mt-3">
                    @if (docDe(req.id)) { <p class="text-xs font-semibold mb-1">Subir versión corregida</p> }
                    <div class="flex gap-2 flex-wrap mb-2">
                      <label class="text-xs text-on-surface-variant">Quién lo emitió (opcional)
                        <input [(ngModel)]="datosDe(req.id).emisor" maxlength="150" class="campo block w-56 max-w-full" placeholder="Ej.: Universidad Mayor de San Simón" />
                      </label>
                      <label class="text-xs text-on-surface-variant">Fecha de emisión (opcional)
                        <input type="date" [(ngModel)]="datosDe(req.id).fechaEmision" [max]="hoy" class="campo block" />
                      </label>
                    </div>
                    @if (req.tipoPermitido !== 'ENLACE') {
                      <div>
                        <div class="flex items-center gap-2">
                          <input type="file" [attr.accept]="acceptPara(req.tipoPermitido)" (change)="archivoSeleccionado($event, req)" class="text-xs w-48" />
                          <button (click)="subirArchivo(req)" [disabled]="subiendo[req.id]"
                            class="px-3 py-1.5 rounded-lg bg-primary text-white text-xs font-bold hover:bg-primary-dark transition-colors disabled:opacity-50">
                            {{ subiendo[req.id] ? 'Subiendo...' : 'Subir' }}
                          </button>
                        </div>
                        @if (erroresCampo['doc-' + req.id]) { <p class="text-xs text-error mt-1">Selecciona un archivo primero</p> }
                      </div>
                    } @else {
                      <div>
                        <div class="flex items-center gap-2">
                          <input [(ngModel)]="rutas[req.id]" (ngModelChange)="erroresCampo['doc-' + req.id] = false"
                            class="campo w-44" [class.campo-invalido]="erroresCampo['doc-' + req.id]" placeholder="https://..." />
                          <button (click)="subirEnlace(req)" class="px-3 py-1.5 rounded-lg bg-primary text-white text-xs font-bold hover:bg-primary-dark transition-colors">Subir</button>
                        </div>
                        @if (erroresCampo['doc-' + req.id]) { <p class="text-xs text-error mt-1">Campo requerido</p> }
                      </div>
                    }
                  </div>
                }
                @if (docDe(req.id); as doc) {
                  @if (doc.versiones.length > 1) {
                    <details class="mt-2">
                      <summary class="text-xs font-semibold text-on-surface-variant cursor-pointer">Versiones anteriores ({{ doc.versiones.length - 1 }})</summary>
                      <ul class="mt-2 space-y-1">
                        @for (v of doc.versiones.slice(0, -1); track v.numero) {
                          <li class="text-xs">
                            <b>Versión {{ v.numero }}</b> · {{ v.fechaCarga | date:'dd/MM/yyyy HH:mm' }}
                            <button type="button" (click)="verDocumento(doc, v)" [attr.aria-label]="'Ver versión ' + v.numero" class="ml-1 font-semibold text-primary hover:underline">Ver</button>
                            @if (v.motivo) { <span class="block text-on-surface-variant break-words">{{ v.motivo }}</span> }
                          </li>
                        }
                      </ul>
                    </details>
                  }
                }
                </div>
              } @empty { <p class="text-sm text-on-surface-variant">Este programa no pide documentos.</p> }
            </div>
          </div>

          }

          @if (paso() === 'preguntas') {
            <div>
              <p class="mb-4 text-on-surface-variant">Guarda cada respuesta. Según lo que contestes pueden aparecer otras preguntas.</p>
              @if (preguntas().length === 0) { <p class="text-on-surface-variant">Este programa no tiene preguntas.</p> }
              <div class="space-y-3">
                @for (q of preguntasVisibles(); track q.id) {
                  <div class="bg-surface-low rounded-lg p-3">
                    <p class="text-sm font-semibold text-primary mb-2">{{ $index + 1 }}. {{ q.enunciado }}@if (!q.obligatoria) { <span class="font-normal text-xs text-on-surface-variant"> (opcional)</span> }</p>
                    @if (respuestas()[q.id] && !editando[q.id]) {
                      <p class="text-sm whitespace-pre-line">{{ legible(respuestas()[q.id]) }}</p>
                      @if (esEditable()) {
                        <div class="flex justify-end gap-3 mt-2">
                          <button (click)="iniciarEdicion(q)" class="text-xs font-semibold text-primary hover:underline flex items-center gap-1">
                            <span class="material-symbols-outlined text-[16px]">edit</span> Editar
                          </button>
                          <button (click)="eliminarRespuesta(q)" class="text-xs font-semibold text-error hover:underline flex items-center gap-1">
                            <span class="material-symbols-outlined text-[16px]">delete</span> Eliminar
                          </button>
                        </div>
                      }
                    } @else if (esEditable()) {
                      <app-campo-respuesta [pregunta]="q" [invalido]="!!erroresRespuesta[q.id]" [valor]="borradores[q.id] || ''"
                        (valorChange)="borradores[q.id] = $event; erroresRespuesta[q.id] = null" />
                      @if (erroresRespuesta[q.id]; as e) { <p class="text-xs text-error mt-1" role="alert">{{ e }}</p> }
                      <div class="flex justify-end gap-3 mt-2">
                        @if (respuestas()[q.id]) {
                          <button (click)="cancelarEdicion(q)" class="px-3 py-1.5 rounded-lg text-on-surface-variant hover:bg-surface-high text-xs font-semibold">Cancelar</button>
                        }
                        <button (click)="responder(q)" class="px-3 py-1.5 rounded-lg bg-primary text-white text-xs font-bold hover:bg-primary-dark transition-colors">Guardar respuesta</button>
                      </div>
                    } @else {
                      <p class="text-sm">(sin respuesta)</p>
                    }
                  </div>
                }
              </div>
            </div>
          }

          @if (paso() === 'revision') {
            <ol class="flex flex-wrap gap-x-2 gap-y-1 text-on-surface-variant" aria-label="Recorrido de tu postulación">
              @for (e of ETAPAS; track e; let i = $index; let ultima = $last) {
                <li [attr.aria-current]="i === etapa() ? 'step' : null"><span [class]="i === etapa() ? 'font-semibold text-primary' : i < etapa() ? 'text-secondary' : ''">{{ e }}</span>{{ ultima ? '' : ' →' }}</li>
              }
            </ol>
            @if (po.estado === 'INCOMPLETA' && !errorCarga()) {
              @if (faltantes().length > 0) {
                <div>
                  <p class="font-semibold mb-2">Te falta:</p>
                  <ul class="space-y-1.5">
                    @for (f of faltantes(); track f.paso + f.nombre) {
                      <li class="flex items-baseline justify-between gap-4 border-b border-outline-variant pb-1.5"><span>{{ f.nombre }}</span>
                        <button type="button" (click)="paso.set(f.paso)" class="text-primary font-semibold hover:underline shrink-0" [attr.aria-label]="'Completar ' + f.nombre">Completar</button></li>
                    }
                  </ul>
                </div>
              } @else if (cargado()) {
                <p>Ya no te falta nada por completar.</p>
              }
            }
          @if (po.estado === 'PENDIENTE') {
            <div class="p-3 rounded-lg bg-primary-fixed text-primary text-sm flex items-center gap-2">
              <span class="material-symbols-outlined text-[20px]">hourglass_top</span>
              Todo completo. Tu postulación está <b>pendiente de evaluación</b>.
            </div>
          }
          @if (po.estado === 'EVALUADA') {
            <div class="p-3 rounded-lg bg-primary-fixed text-primary text-sm flex items-center gap-2">
              <span class="material-symbols-outlined text-[20px]">hourglass_top</span>
              Tu postulación ya fue evaluada. Falta la decisión final: te avisaremos por correo.
            </div>
          }
          @if (decidida()) {
            <div class="rounded-lg p-4" [class]="po.estado === 'RECHAZADA' ? 'bg-error-container text-on-error-container' : 'bg-secondary-light text-on-secondary-container'">
              <p class="font-bold flex items-center gap-2">
                <span class="material-symbols-outlined">{{ po.estado === 'ACEPTADA' ? 'check_circle' : 'info' }}</span>
                {{ po.estado === 'ACEPTADA' ? '¡Felicidades! Tu postulación fue aceptada.' : 'Tu postulación no fue aceptada en esta ocasión.' }}
              </p>
            </div>
          }
          }
        </div>
        @if (paso() !== 'revision') {
          <div class="flex justify-end px-6 py-4 border-t border-outline-variant">
            <button type="button" (click)="siguiente()" class="px-5 py-2.5 rounded-lg font-semibold bg-primary text-white hover:bg-primary-dark transition-colors">{{ paso() === 'documentos' ? 'Seguir con las preguntas' : 'Revisar mi postulación' }}</button>
          </div>
        }
      </div>
    }
  </div>
  `,
  styles: [`
    .campo { padding:.4rem .6rem; border:1px solid #c5c5d3; border-radius:.5rem; outline:none; font-size:.85rem; }
    .campo:focus { border-color:#1d4e74; box-shadow:0 0 0 2px rgba(29,78,116,.2); }
    .campo-invalido { border-color:#ba1a1a; }
  `],
})
export class PortalPostulacionDetalleComponent implements OnInit {
  readonly ETAPAS = ['Completar', 'Evaluación', 'Decisión', 'Resultado'];
  paso = signal<PasoPostulacion>('revision');
  cargado = signal(false);
  errorCarga = signal(false);
  postulacion = signal<PostulacionResponse | null>(null);
  cargando = signal(true);
  readonly mensaje: Signal<string | null>;
  readonly mensajeError: Signal<boolean>;

  requisitos = signal<ReqDocumentoResponse[]>([]);
  documentos = signal<DocumentoResponse[]>([]);
  preguntas = signal<PreguntaResponse[]>([]);
  respuestas = signal<Record<number, RespuestaResponse>>({});

  editando: Record<number, boolean> = {};
  borradores: Record<number, string> = {};
  rutas: Record<number, string> = {};
  archivos: Record<number, File> = {};
  subiendo: Record<number, boolean> = {};
  datos: Record<number, DatosDocumento> = {};
  hoy = hoy();
  erroresCampo: Record<string, boolean> = {};
  erroresRespuesta: Record<number, string | null> = {};

  // Las condicionales aparecen al guardar la respuesta de la que dependen.
  preguntasVisibles = computed(() => preguntasQueAplican(this.preguntas(),
    Object.fromEntries(Object.entries(this.respuestas()).map(([id, r]) => [id, r.respuesta]))));

  /** Lo obligatorio que aún no entregó o que debe corregir, con el paso donde se completa. */
  faltantes = computed<{ nombre: string; paso: PasoPostulacion }[]>(() => [
    ...this.requisitos().filter(r => r.obligatorio && this.admiteEntrega(r.id))
      .map(r => ({ nombre: r.nombreDocumento + (this.docDe(r.id) ? ' (corregir)' : ''), paso: 'documentos' as const })),
    ...this.preguntasVisibles().filter(q => q.obligatoria && !this.respuestas()[q.id]).map(q => ({ nombre: q.enunciado, paso: 'preguntas' as const })),
  ]);

  pasos = computed<{ id: PasoPostulacion; titulo: string; detalle: string; listo: boolean }[]>(() => {
    const faltan = (paso: PasoPostulacion) => this.faltantes().filter(f => f.paso === paso).length;
    const detalle = (n: number) => !this.cargado() ? '' : n === 0 ? 'Completo' : n === 1 ? 'Falta 1' : `Faltan ${n}`;
    return [
      { id: 'documentos', titulo: 'Documentos', detalle: detalle(faltan('documentos')), listo: this.cargado() && faltan('documentos') === 0 },
      { id: 'preguntas', titulo: 'Preguntas', detalle: detalle(faltan('preguntas')), listo: this.cargado() && faltan('preguntas') === 0 },
      { id: 'revision', titulo: 'Revisión', detalle: this.decidida() ? 'Con resultado' : this.postulacion()?.estado === 'INCOMPLETA' ? 'Por completar' : 'Entregada', listo: this.etapa() > 0 },
    ];
  });

  etapa = computed(() => {
    const estado = this.postulacion()?.estado;
    return estado === 'INCOMPLETA' ? 0 : estado === 'PENDIENTE' ? 1 : estado === 'EVALUADA' ? 2 : 3;
  });

  queSigue = computed(() => {
    switch (this.postulacion()?.estado) {
      case 'INCOMPLETA': return 'Completa los pasos. Cuando no falte nada, se entrega sola para evaluación.';
      case 'PENDIENTE': return 'Entregada. Todavía puedes corregirla hasta que la evalúen.';
      case 'EVALUADA': return 'Ya no se puede modificar.';
      case 'ACEPTADA': return 'Sigue tu avance en «Mis postulaciones»; al terminar, tu resultado estará en «Programas realizados».';
      default: return 'Este proceso terminó.';
    }
  });

  private idPostulacion!: number;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private postulacionService: PostulacionService,
    private documentoService: DocumentoService,
    private reqDocService: ReqDocumentoService,
    private preguntaService: PreguntaService,
    private respuestaService: RespuestaService,
    private confirmDialog: ConfirmDialogService,
    private toast: ToastService,
  ) {
    this.mensaje = toast.mensaje;
    this.mensajeError = toast.esError;
  }

  ngOnInit(): void {
    const idParam = Number(this.route.snapshot.paramMap.get('id'));
    if (!idParam) { this.router.navigate(['/portal/mis-postulaciones']); return; }
    this.idPostulacion = idParam;

    this.postulacionService.obtenerPorId(idParam).subscribe({
      next: (po) => {
        this.postulacion.set(po);
        this.cargando.set(false);
        this.cargarDependencias(po);
      },
      error: () => { this.cargando.set(false); this.router.navigate(['/portal/mis-postulaciones']); },
    });
  }

  private cargarDependencias(po: PostulacionResponse): void {
    // Juntos: si se mostraran los requisitos sin saber qué se entregó, una corrección no partiría de los datos de la versión observada.
    forkJoin({
      requisitos: this.reqDocService.listarPorPrograma(po.idPrograma),
      documentos: this.documentoService.listarPorPostulacion(po.id),
      preguntas: this.preguntaService.listarPorPrograma(po.idPrograma),
      respuestas: this.respuestaService.listarPorPostulacion(po.id),
    }).subscribe({
      next: (d) => {
        this.requisitos.set(d.requisitos);
        this.documentos.set(d.documentos);
        this.preguntas.set(d.preguntas);
        d.respuestas.forEach(r => { this.borradores[r.idPregunta] = r.respuesta; });
        this.respuestas.set(Object.fromEntries(d.respuestas.map(r => [r.idPregunta, r])));
        this.cargado.set(true);
        // Empieza donde quedó: en lo primero que falta.
        if (po.estado === 'INCOMPLETA') this.paso.set(this.faltantes()[0]?.paso ?? 'revision');
      },
      error: () => { this.errorCarga.set(true); this.notificar('No se pudieron cargar los documentos. Actualiza la página.', true); },
    });
  }

  siguiente(): void {
    this.paso.set(this.paso() === 'documentos' ? 'preguntas' : 'revision');
  }

  decidida(): boolean {
    const estado = this.postulacion()?.estado;
    return estado === 'ACEPTADA' || estado === 'RECHAZADA';
  }

  esEditable(): boolean {
    const po = this.postulacion();
    return !!po && (po.estado === 'INCOMPLETA' || po.estado === 'PENDIENTE');
  }

  docDe(idReq: number): DocumentoResponse | undefined {
    return this.documentos().find(d => d.idReqDocumento === idReq);
  }

  /** Lo escrito para la próxima entrega; una corrección parte de los datos de la versión observada. */
  datosDe(idReq: number): DatosDocumento {
    if (!this.datos[idReq]) {
      const actual = this.docDe(idReq)?.versiones.at(-1);
      this.datos[idReq] = { emisor: actual?.emisor ?? null, fechaEmision: actual?.fechaEmision ?? null };
    }
    return this.datos[idReq];
  }

  /** Falta entregarlo, o hay que corregirlo. */
  admiteEntrega(idReq: number): boolean {
    const doc = this.docDe(idReq);
    return !doc || doc.estado === 'OBSERVADO';
  }

  // Una corrección devuelve el mismo documento, con otra versión.
  private documentoEntregado(doc: DocumentoResponse): void {
    this.documentos.update(l => [...l.filter(d => d.id !== doc.id), doc]);
    delete this.rutas[doc.idReqDocumento];
    delete this.datos[doc.idReqDocumento];
  }

  subirEnlace(req: ReqDocumentoResponse): void {
    const ruta = this.rutas[req.id];
    if (!ruta) { this.erroresCampo['doc-' + req.id] = true; return; }
    this.documentoService.registrar({ idPostulacion: this.idPostulacion, idReqDocumento: req.id, rutaArchivo: ruta, tipo: req.tipoPermitido as TipoDocumento, ...this.datosParaEnviar(req.id) })
      .subscribe({
        next: (doc) => {
          this.documentoEntregado(doc);
          this.refrescarEstado();
          this.notificar('Documento cargado', false);
        },
        error: (err) => this.notificar(err.mensaje || 'Error al subir documento', true),
      });
  }

  // Un campo de fecha vaciado queda en '' y el servidor espera null.
  private datosParaEnviar(idReq: number): DatosDocumento {
    const { emisor, fechaEmision } = this.datosDe(idReq);
    return { emisor: emisor || null, fechaEmision: fechaEmision || null };
  }

  archivoSeleccionado(event: Event, req: ReqDocumentoResponse): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];
    if (archivo) this.archivos[req.id] = archivo;
  }

  subirArchivo(req: ReqDocumentoResponse): void {
    const archivo = this.archivos[req.id];
    if (!archivo) { this.erroresCampo['doc-' + req.id] = true; return; }
    this.subiendo[req.id] = true;
    this.documentoService.subirArchivo(this.idPostulacion, req.id, archivo, this.datosParaEnviar(req.id)).subscribe({
      next: (doc) => {
        delete this.subiendo[req.id];
        delete this.archivos[req.id];
        this.documentoEntregado(doc);
        this.refrescarEstado();
        this.notificar('Documento cargado', false);
      },
      error: (err) => {
        delete this.subiendo[req.id];
        this.notificar(err.mensaje || 'Error al subir el archivo', true);
      },
    });
  }

  async quitarDocumento(doc: DocumentoResponse): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Quitar documento',
      mensaje: '¿Quitar este documento? Vas a tener que volver a subirlo.',
      textoConfirmar: 'Quitar',
      peligroso: true,
    });
    if (!confirmado) return;

    this.documentoService.eliminar(doc.id).subscribe({
      next: () => {
        this.documentos.update(l => l.filter(d => d.id !== doc.id));
        this.refrescarEstado();
        this.notificar('Documento eliminado. Ya puedes volver a subirlo.', false);
      },
      error: (err) => this.notificar(err.mensaje || 'No se pudo eliminar el documento', true),
    });
  }

  verDocumento(doc: DocumentoResponse, version: DocumentoVersion = doc.versiones[doc.versiones.length - 1]): void {
    if (version.tipo === 'ENLACE') {
      if (!esEnlaceWeb(version.enlace)) { this.notificar('El enlace no es una dirección web válida.', true); return; }
      this.documentoService.registrarConsultaDeEnlace(doc.id, version.numero).subscribe({
        next: () => abrirEnlace(version.enlace!),
        error: () => this.notificar('No se pudo abrir el enlace.', true),
      });
      return;
    }
    this.documentoService.obtenerArchivo(doc.id, 'CONSULTA', version.numero).subscribe({
      next: abrirBlob,
      error: () => this.notificar('No se pudo abrir el archivo.', true),
    });
  }

  labelTipo(tipo: string): string {
    const map: Record<string, string> = { PDF: 'Archivo PDF', WORD: 'Archivo Word', PNG: 'Imagen PNG', ENLACE: 'Enlace' };
    return map[tipo] ?? tipo;
  }

  // Solo deja elegir el formato que este requisito pide; el backend además valida el contenido real, no solo esto.
  acceptPara(tipo: string): string {
    const map: Record<string, string> = { PDF: '.pdf', WORD: '.doc,.docx', PNG: '.png' };
    return map[tipo] ?? '';
  }

  iniciarEdicion(q: PreguntaResponse): void {
    this.borradores[q.id] = this.respuestas()[q.id]?.respuesta ?? '';
    this.editando[q.id] = true;
  }

  cancelarEdicion(q: PreguntaResponse): void {
    this.borradores[q.id] = this.respuestas()[q.id]?.respuesta ?? '';
    this.editando[q.id] = false;
  }

  responder(q: PreguntaResponse): void {
    const texto = this.borradores[q.id];
    const error = errorDeRespuesta(q, texto);
    if (error) { this.erroresRespuesta[q.id] = error; return; }
    this.respuestaService.guardar({ idPostulacion: this.idPostulacion, idPregunta: q.id, respuesta: texto }).subscribe({
      next: (r) => {
        this.respuestas.update(m => ({ ...m, [q.id]: r }));
        this.recargarRespuestas();
        this.editando[q.id] = false;
        this.refrescarEstado();
        this.notificar('Respuesta guardada', false);
      },
      error: (err) => this.notificar(err.mensaje || 'Error al guardar respuesta', true),
    });
  }

  async eliminarRespuesta(q: PreguntaResponse): Promise<void> {
    const respuesta = this.respuestas()[q.id];
    if (!respuesta) return;
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Eliminar respuesta',
      mensaje: '¿Eliminar esta respuesta? Vas a tener que volver a escribirla.',
      textoConfirmar: 'Eliminar',
      peligroso: true,
    });
    if (!confirmado) return;

    this.respuestaService.eliminar(respuesta.id).subscribe({
      next: () => {
        this.respuestas.update(m => { const copia = { ...m }; delete copia[q.id]; return copia; });
        this.borradores[q.id] = '';
        this.recargarRespuestas();
        this.refrescarEstado();
        this.notificar('Respuesta eliminada', false);
      },
      error: (err) => this.notificar(err.mensaje || 'No se pudo eliminar la respuesta', true),
    });
  }

  // El servidor decide qué respuestas siguen aplicando: una condicional puede dejar de contar o volver a hacerlo.
  private recargarRespuestas(): void {
    this.respuestaService.listarPorPostulacion(this.idPostulacion).subscribe(rs =>
      this.respuestas.set(Object.fromEntries(rs.map(r => [r.idPregunta, r]))));
  }

  legible(r: RespuestaResponse): string {
    return respuestaLegible(r.tipo, r.respuesta);
  }

  private refrescarEstado(): void {
    this.postulacionService.obtenerPorId(this.idPostulacion).subscribe(actual =>
      this.postulacion.update(p => p ? { ...p, estado: actual.estado } : p));
  }

  badge = badgePostulacion;
  badgeDocumento = badgeDocumento;
  labelDocumento = labelDocumento;

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
