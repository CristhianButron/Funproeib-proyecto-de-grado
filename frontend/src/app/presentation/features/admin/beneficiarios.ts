import { Component, OnInit, Signal, computed, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DocumentoService } from '../../../application/services/documento.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { ToastService } from '../../shared/services/toast.service';
import { AuthService } from '../../../application/services/auth.service';
import { SelectBuscableComponent } from '../../shared/components/select-buscable.component';
import { DocumentoResponse } from '../../../domain/models/documento.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { PostulacionResponse, EstadoAprovechamiento } from '../../../domain/models/postulacion.model';
import { ResumenAvance } from '../../../domain/models/seguimiento.model';
import { badgeAprovechamiento, colorBordeAprovechamiento, colorTextoAprovechamiento } from '../../shared/utils/estado-colores';
import { programaFinalizo } from '../../../domain/rules/fechas';
import { ExpedienteDocumentosComponent } from './expediente-documentos';

const LABEL_APROVECHAMIENTO: Record<EstadoAprovechamiento, string> = {
  PENDIENTE: 'Pendiente', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', ABANDONO: 'Abandono',
};

// A diferencia de "Postulantes" (trámite) y "Reportes" (solo lectura), acá se registra el estado final de cada beneficiario.
@Component({
  selector: 'app-beneficiarios',
  imports: [FormsModule, RouterLink, SelectBuscableComponent, ExpedienteDocumentosComponent],
  template: `
  <div>
    <div class="mb-6">
      <h1 class="text-3xl font-extrabold text-primary-dark">Beneficiarios</h1>
      <p class="text-on-surface-variant">Registra el estado final de los postulantes aceptados en cada programa.</p>
    </div>

    <div class="bg-white rounded-xl shadow-card border border-outline-variant p-4 mb-6 flex flex-wrap items-center gap-3">
      <span class="material-symbols-outlined text-primary">filter_alt</span>
      <div class="max-w-md flex-1 min-w-[220px]">
        <app-select-buscable [opciones]="opcionesPrograma()" [valor]="programaSel" placeholder="Seleccione un programa..."
          (cambio)="onProgramaChange($event)" />
      </div>
      @if (programaSel) {
        <div class="flex items-center gap-2 flex-1 min-w-[220px] max-w-sm">
          <span class="material-symbols-outlined text-on-surface-variant">search</span>
          <input [(ngModel)]="busqueda" class="campo" placeholder="Buscar beneficiario por nombre..." />
        </div>
      }
    </div>

    @if (!programaSel) {
      @if (programasFinalizados().length > 0) {
        <div class="grid grid-cols-2 sm:grid-cols-3 gap-3 mb-6">
          <div class="bg-white p-4 rounded-xl shadow-card border-l-4 border-primary">
            <p class="text-[11px] text-on-surface-variant uppercase font-bold">Programas finalizados</p>
            <p class="text-2xl font-extrabold text-primary">{{ programasFinalizados().length }}</p>
          </div>
          <div class="bg-white p-4 rounded-xl shadow-card border-l-4 border-secondary">
            <p class="text-[11px] text-on-surface-variant uppercase font-bold">Total de beneficiarios</p>
            <p class="text-2xl font-extrabold text-secondary">{{ totalBeneficiariosGlobal() }}</p>
          </div>
        </div>

        <p class="text-sm font-bold text-on-surface-variant uppercase tracking-wide mb-3">Elige una convocatoria</p>
        <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
          @for (p of programasFinalizados(); track p.id) {
            <button type="button" (click)="onProgramaChange(p.id)"
              class="text-left bg-white rounded-xl shadow-card hover:shadow-card-hover transition-shadow border border-outline-variant p-5">
              <div class="flex items-center justify-between mb-2">
                <span class="inline-flex items-center gap-1 text-xs font-bold uppercase text-on-surface-variant">
                  <span class="material-symbols-outlined text-[16px]">{{ iconoTipo(p.tipo) }}</span> {{ p.tipo }}
                </span>
                <span class="px-2.5 py-1 rounded-full text-xs font-bold bg-secondary-light text-on-secondary-container">
                  {{ p.totalBeneficiarios }} beneficiario{{ p.totalBeneficiarios === 1 ? '' : 's' }}
                </span>
              </div>
              <h3 class="font-bold text-on-surface leading-tight">{{ p.nombre }}</h3>
              @if (p.edicion) { <p class="text-xs text-on-surface-variant mt-0.5">Edición {{ p.edicion }}</p> }
              <p class="text-xs text-on-surface-variant mt-2 flex items-center gap-1">
                <span class="material-symbols-outlined text-[14px]">event</span> Finalizó el {{ p.fechaFin }}
              </p>
            </button>
          }
        </div>
      } @else {
        <div class="text-center py-20 bg-white rounded-xl border border-outline-variant text-on-surface-variant">
          <span class="material-symbols-outlined text-5xl text-outline-variant">workspace_premium</span>
          <p class="mt-3 font-semibold text-on-surface">Todavía no hay programas finalizados</p>
          <p class="text-sm mt-1">Cuando un programa llegue a su fecha de fin, aparecerá acá para registrar a sus beneficiarios.</p>
        </div>
      }
    } @else {
      <div class="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-6">
        @for (e of resumenEstados(); track e.estado) {
          <div class="bg-white p-4 rounded-xl shadow-card border-l-4" [class]="colorBorde(e.estado)">
            <p class="text-[11px] text-on-surface-variant uppercase font-bold">{{ LABEL_APROVECHAMIENTO[e.estado] }}</p>
            <p class="text-2xl font-extrabold" [class]="colorTexto(e.estado)">{{ e.cantidad }}</p>
          </div>
        }
      </div>
      <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden">
        @if (cargando()) {
          <p class="p-6 text-on-surface-variant">Cargando...</p>
        } @else {
          <p class="px-6 pt-4 text-xs text-on-surface-variant">
            Abandono se puede marcar en cualquier momento. Aprobado/Reprobado solo una vez que el programa finalice{{ programaYaFinalizo() ? '' : ' (' + fechaFinProgramaSel() + ')' }}.
          </p>
          <div class="overflow-x-auto">
          <table class="w-full text-left">
            <thead class="bg-surface-low">
              <tr>
                <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Beneficiario</th>
                <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Fecha de postulación</th>
                <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Avance</th>
                <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Estado final</th>
                <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase text-right">Acciones</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-outline-variant">
              @for (b of beneficiariosFiltrados(); track b.id) {
                <tr class="hover:bg-surface-low transition-colors">
                  <td class="px-6 py-4 font-semibold text-primary">{{ b.nombrePostulante }}</td>
                  <td class="px-6 py-4 text-sm">{{ b.fechaPostulacion }}</td>
                  <td class="px-6 py-4 text-sm">
                    @if (avances().get(b.id); as a) {
                      <p class="font-bold">{{ a.porcentaje === null ? 'Sin módulos' : a.porcentaje + ' %' }}</p>
                      @if (a.sinInformacion > 0) { <p class="text-xs text-amber-700">Faltan datos de {{ a.sinInformacion }} de {{ a.total }} módulos</p> }
                    }
                  </td>
                  <td class="px-6 py-4">
                    @if (auth.tienePermiso('BENEFICIARIOS_EDITAR')) {
                      <div class="flex flex-wrap gap-2">
                        @for (e of estadosAprovechamiento; track e) {
                          <button (click)="actualizarAprovechamiento(b, e)"
                            [disabled]="!programaYaFinalizo() && (e === 'APROBADO' || e === 'REPROBADO')"
                            class="px-3 py-1.5 rounded-lg text-xs font-bold border transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
                            [class]="b.estadoAprovechamiento === e ? badge(e) + ' border-transparent' : 'border-outline-variant text-on-surface-variant hover:bg-surface-low'">
                            {{ LABEL_APROVECHAMIENTO[e] }}
                          </button>
                        }
                      </div>
                    } @else {
                      <span class="px-3 py-1.5 rounded-lg text-xs font-bold" [class]="badge(b.estadoAprovechamiento)">{{ LABEL_APROVECHAMIENTO[b.estadoAprovechamiento] }}</span>
                    }
                  </td>
                  <td class="px-6 py-4 text-right">
                    <div class="flex flex-wrap justify-end gap-2">
                    <button type="button" (click)="alternarDocumentos(b)" [attr.aria-expanded]="abierto() === b.id" [attr.aria-label]="'Documentos de ' + b.nombrePostulante"
                      class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-outline-variant text-on-surface-variant hover:bg-surface-high transition-colors text-sm font-semibold">
                      <span class="material-symbols-outlined text-[18px]" aria-hidden="true">{{ abierto() === b.id ? 'expand_less' : 'expand_more' }}</span> Documentos
                    </button>
                    <a [routerLink]="['../beneficiarios', b.id]" class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-primary text-primary hover:bg-primary hover:text-white transition-colors text-sm font-semibold">
                      <span class="material-symbols-outlined text-[18px]">badge</span> Ver ficha
                    </a>
                    </div>
                  </td>
                </tr>
                @if (abierto() === b.id) {
                  <tr>
                    <td colspan="5" class="px-6 py-4">
                      @if (documentos(); as docs) {
                        <app-expediente-documentos [documentos]="docs" [estadoPostulacion]="b.estado" [historialAbierto]="true" (revisado)="documentoRevisado($event)" />
                      } @else {
                        <p class="text-sm text-on-surface-variant" role="status">Cargando documentos...</p>
                      }
                    </td>
                  </tr>
                }
              } @empty {
                <tr><td colspan="5" class="px-6 py-10 text-center text-on-surface-variant">
                  @if (busqueda.trim()) {
                    Ningún beneficiario coincide con "{{ busqueda }}".
                  } @else {
                    Este programa todavía no tiene beneficiarios (postulantes aceptados).
                  }
                </td></tr>
              }
            </tbody>
          </table>
          </div>
        }
      </div>
    }
  </div>
  `,
  styles: [`
    .campo { width:100%; padding:.5rem .7rem; border:1px solid #c5c5d3; border-radius:.5rem; outline:none; font-size:.875rem; }
    .campo:focus { border-color:#1d4e74; box-shadow:0 0 0 2px rgba(29,78,116,.2); }
  `],
})
export class BeneficiariosComponent implements OnInit {
  LABEL_APROVECHAMIENTO = LABEL_APROVECHAMIENTO;
  estadosAprovechamiento: EstadoAprovechamiento[] = ['PENDIENTE', 'ABANDONO', 'APROBADO', 'REPROBADO'];

  programas = signal<ProgramaResponse[]>([]);
  opcionesPrograma = computed(() => this.programas().map(p => ({ id: p.id, nombre: p.nombre })));
  beneficiarios = signal<PostulacionResponse[]>([]);
  // Por postulación; si no se pudo cargar, la lista funciona igual sin la columna.
  avances = signal<Map<number, ResumenAvance>>(new Map());
  programaSel: number | null = null;
  busqueda = '';
  cargando = signal(false);

  beneficiariosFiltrados = computed(() => {
    const texto = this.busqueda.trim().toLowerCase();
    const lista = this.beneficiarios();
    if (!texto) return lista;
    return lista.filter(b => b.nombrePostulante.toLowerCase().includes(texto));
  });

  resumenEstados = computed(() => {
    const lista = this.beneficiarios();
    return this.estadosAprovechamiento.map(estado => ({ estado, cantidad: lista.filter(b => b.estadoAprovechamiento === estado).length }));
  });

  // Mientras no se eligió programa: accesos directos a las convocatorias ya finalizadas, en vez de pantalla vacía.
  programasFinalizados = computed(() => {
    return this.programas()
      .filter(p => programaFinalizo(p))
      .sort((a, b) => b.fechaFin.localeCompare(a.fechaFin));
  });

  totalBeneficiariosGlobal = computed(() =>
    this.programasFinalizados().reduce((suma, p) => suma + p.totalBeneficiarios, 0)
  );

  /** La postulación con sus documentos desplegados. */
  abierto = signal<number | null>(null);
  documentos = signal<DocumentoResponse[] | null>(null);
  private pedidoDocumentos?: Subscription;

  readonly mensaje: Signal<string | null>;
  readonly mensajeError: Signal<boolean>;

  constructor(
    private programaService: ProgramaService,
    private postulacionService: PostulacionService,
    private seguimientoService: SeguimientoService,
    private documentoService: DocumentoService,
    private route: ActivatedRoute,
    private toast: ToastService,
    public auth: AuthService,
  ) {
    this.mensaje = toast.mensaje;
    this.mensajeError = toast.esError;
  }

  ngOnInit(): void {
    this.programaService.listarTodos().subscribe(d => this.programas.set(d));
    // Permite llegar con un programa preseleccionado desde "Programas" (?programa=<id>), sin elegirlo de nuevo en el filtro.
    const idPrograma = this.route.snapshot.queryParamMap.get('programa');
    if (idPrograma) {
      this.programaSel = +idPrograma;
      this.cargarBeneficiarios(this.programaSel);
    }
  }

  onProgramaChange(idPrograma: number | null): void {
    this.programaSel = idPrograma;
    this.busqueda = '';
    this.cargarBeneficiarios(idPrograma);
  }

  programaYaFinalizo(): boolean {
    const p = this.programaSel ? this.programas().find(x => x.id === this.programaSel) : null;
    return programaFinalizo(p);
  }

  fechaFinProgramaSel(): string {
    const p = this.programaSel ? this.programas().find(x => x.id === this.programaSel) : null;
    return p ? 'finaliza el ' + p.fechaFin : '';
  }

  alternarDocumentos(b: PostulacionResponse): void {
    const cerrar = this.abierto() === b.id;
    this.cerrarDocumentos();
    if (cerrar) return;
    this.abierto.set(b.id);
    this.pedidoDocumentos = this.documentoService.listarPorPostulacion(b.id).subscribe({
      next: (docs) => this.documentos.set(docs),
      error: () => { this.cerrarDocumentos(); this.notificar('No se pudieron cargar los documentos.', true); },
    });
  }

  documentoRevisado(d: DocumentoResponse): void {
    this.documentos.update(l => l && l.map(x => x.id === d.id ? d : x));
  }

  private cerrarDocumentos(): void {
    this.pedidoDocumentos?.unsubscribe();
    this.abierto.set(null);
    this.documentos.set(null);
  }

  cargarBeneficiarios(idPrograma: number | null): void {
    this.cerrarDocumentos();
    if (!idPrograma) { this.beneficiarios.set([]); return; }
    this.cargando.set(true);
    this.avances.set(new Map());
    this.seguimientoService.listarPorPrograma(idPrograma).subscribe({
      next: (lista) => { if (this.programaSel === idPrograma) this.avances.set(new Map(lista.map(p => [p.idPostulacion, p.resumen]))); },
      error: () => this.notificar('No se pudo cargar el avance por módulo.', true),
    });
    this.postulacionService.listarPorPrograma(idPrograma).subscribe({
      next: (d) => {
        this.beneficiarios.set(d.filter(po => po.estado === 'ACEPTADA'));
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }

  actualizarAprovechamiento(b: PostulacionResponse, estado: EstadoAprovechamiento): void {
    this.postulacionService.registrarAprovechamiento(b.id, estado).subscribe({
      next: (actualizado) => {
        b.estadoAprovechamiento = actualizado.estadoAprovechamiento;
        this.beneficiarios.update(list => [...list]);
        this.notificar('Estado actualizado a ' + actualizado.estadoAprovechamiento, false);
      },
      error: (err) => this.notificar(err.mensaje ?? 'No se pudo actualizar el estado de aprovechamiento.', true),
    });
  }

  badge = badgeAprovechamiento;
  colorBorde = colorBordeAprovechamiento;
  colorTexto = colorTextoAprovechamiento;

  iconoTipo(tipo: string): string {
    const map: Record<string, string> = { DIPLOMADO: 'school', CURSO: 'menu_book', TALLER: 'construction' };
    return map[tipo] ?? 'school';
  }

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
