import { Component, OnInit, Signal, signal } from '@angular/core';
import { Location } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { AuthService } from '../../../application/services/auth.service';
import { ToastService } from '../../shared/services/toast.service';
import { PostulacionResponse, EstadoPostulacion, EstadoAprovechamiento } from '../../../domain/models/postulacion.model';
import { DocumentoResponse } from '../../../domain/models/documento.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { badgePostulacion, badgeAprovechamiento } from '../../shared/utils/estado-colores';
import { programaFinalizo } from '../../../domain/rules/fechas';
import { FormsModule } from '@angular/forms';
import { HistorialEstadosComponent } from './historial-estados';
import { ExpedienteDocumentosComponent } from './expediente-documentos';

const LABEL_APROVECHAMIENTO: Record<EstadoAprovechamiento, string> = {
  PENDIENTE: 'Pendiente', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', ABANDONO: 'Abandono',
};

// Ficha de postulación (página propia); una vez ACEPTADA, "Beneficiarios" apunta a FichaBeneficiarioComponent en vez de acá.
@Component({
  selector: 'app-ficha-postulacion',
  imports: [FormsModule, RouterLink, HistorialEstadosComponent, ExpedienteDocumentosComponent],
  template: `
  <div class="max-w-4xl mx-auto">
    <div class="mb-4 flex items-center justify-between flex-wrap gap-2">
      <nav class="flex items-center gap-1.5 text-sm min-w-0" aria-label="Ruta de navegación">
        <a routerLink="../../postulantes" class="font-semibold text-on-surface-variant hover:text-primary transition-colors">Postulantes</a>
        <span class="material-symbols-outlined text-[16px] text-on-surface-variant">chevron_right</span>
        <span class="font-semibold text-on-surface truncate">{{ perfil()?.nombreCompleto || 'Ficha' }}</span>
      </nav>
      <button (click)="volver()" class="text-sm font-semibold text-on-surface-variant hover:text-primary flex items-center gap-1 shrink-0">
        <span class="material-symbols-outlined text-[18px]">arrow_back</span> Volver
      </button>
    </div>

    @if (cargando()) {
      <p class="text-on-surface-variant py-10 text-center">Cargando...</p>
    } @else if (!postulacion()) {
      <div class="bg-white rounded-xl border border-outline-variant p-10 text-center text-on-surface-variant">
        No se encontró la postulación.
      </div>
    } @else {
      <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden">
        <div class="bg-primary text-white px-6 py-5 flex items-center justify-between flex-wrap gap-3">
          <div class="min-w-0">
            <h1 class="font-bold text-xl flex items-center gap-2 truncate"><span class="material-symbols-outlined">badge</span> {{ perfil()?.nombreCompleto }}</h1>
            <p class="text-primary-light text-sm mt-1">{{ postulacion()!.nombrePrograma }} · Postulado el {{ postulacion()!.fechaPostulacion }}</p>
          </div>
          <div class="flex items-center gap-3 shrink-0">
            <span class="px-3 py-1 rounded-full text-xs font-bold bg-white/20">{{ postulacion()!.estado }}</span>
            <button (click)="irAEvaluar()" class="px-4 py-2 rounded-lg bg-white text-primary font-bold hover:bg-surface-low transition-colors flex items-center gap-1.5 text-sm">
              <span class="material-symbols-outlined text-[18px]">fact_check</span> Evaluar
            </button>
          </div>
        </div>

        <div class="p-6 space-y-8">
          <!-- Datos personales -->
          @if (perfil(); as u) {
            <section>
              <h2 class="text-sm font-bold text-primary uppercase tracking-wide mb-4">Datos personales</h2>
              <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-5">
                <div><p class="text-xs text-on-surface-variant uppercase">Nombre</p><p class="font-semibold">{{ u.nombreCompleto }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">CI</p><p class="font-semibold">{{ u.ci }}{{ u.ciExtension ? ' ' + u.ciExtension : '' }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Correo</p><p class="font-semibold">{{ u.correo }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Edad</p><p class="font-semibold">{{ u.edad }} años</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Género</p><p class="font-semibold">{{ u.genero }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Nivel educativo</p><p class="font-semibold">{{ u.nivelEducativo }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Autoidentificación</p><p class="font-semibold">{{ u.autoidentificacionEtnica || '—' }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Estado civil</p><p class="font-semibold">{{ u.estadoCivil || '—' }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Lugar de nacimiento</p><p class="font-semibold">{{ u.ciudadNacimiento }}{{ u.paisNacimiento ? ', ' + u.paisNacimiento : '' }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Provincia de nacimiento</p><p class="font-semibold">{{ u.provinciaNacimiento || '—' }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Ciudad actual de residencia</p><p class="font-semibold">{{ u.ciudad }}{{ u.pais ? ', ' + u.pais : '' }}</p></div>
                <div><p class="text-xs text-on-surface-variant uppercase">Dirección de domicilio</p><p class="font-semibold">{{ u.direccionDomicilio || '—' }}</p></div>
                @if (u.carreras && u.carreras.length > 0) {
                  <div class="sm:col-span-2 lg:col-span-3">
                    <p class="text-xs text-on-surface-variant uppercase">Carrera o profesión</p>
                    <p class="font-semibold">{{ u.carreras.join(', ') }}</p>
                  </div>
                }
              </div>
            </section>
          }

          <!-- Documentos -->
          <section class="border-t border-outline-variant pt-6">
            <div class="flex items-center justify-between gap-3 mb-4">
              <h2 class="text-sm font-bold text-primary uppercase tracking-wide flex items-center gap-2">
                <span class="material-symbols-outlined text-[18px]">folder</span> Documentos
              </h2>
              @if (auth.tienePermiso('POSTULANTES_VER') || auth.tienePermiso('BENEFICIARIOS_VER')) {
                <a [routerLink]="['../../expediente', postulacion()!.idUsuario]" class="text-xs font-semibold text-primary hover:underline">Ver expediente completo</a>
              }
            </div>
            <app-expediente-documentos [documentos]="documentos()" [estadoPostulacion]="postulacion()!.estado" (revisado)="documentoRevisado($event)" />
          </section>

          <!-- Cambiar estado de la postulación -->
          @if (auth.tienePermiso('POSTULANTES_EDITAR')) {
            <section class="border-t border-outline-variant pt-6">
              <h2 class="text-sm font-bold text-primary uppercase tracking-wide mb-4">Cambiar estado de la postulación</h2>
              @if (postulacion()!.decisionesPosibles.length) {
                <input [(ngModel)]="motivo" maxlength="500" placeholder="Motivo (opcional, queda en el historial)" aria-label="Motivo del cambio"
                  class="w-full max-w-xl mb-3 px-3 py-2 rounded-lg border border-outline-variant text-sm outline-none focus:border-primary" />
              }
              <div class="flex flex-wrap items-center gap-2">
                <span class="px-3 py-1.5 rounded-lg text-xs font-bold" [class]="badge(postulacion()!.estado)">{{ postulacion()!.estado }}</span>
                @for (e of postulacion()!.decisionesPosibles; track e) {
                  <button (click)="cambiarEstado(e)"
                    class="px-3 py-1.5 rounded-lg text-xs font-bold border border-outline-variant text-on-surface-variant hover:bg-surface-low transition-colors">
                    Pasar a {{ e }}
                  </button>
                }
              </div>
            </section>
          }

          <!-- Historial: mismos permisos que exige el servidor -->
          @if (auth.tienePermiso('POSTULANTES_VER') || auth.tienePermiso('EVALUACIONES_VER')) {
            <section class="border-t border-outline-variant pt-6">
              <h2 class="text-sm font-bold text-primary uppercase tracking-wide mb-4 flex items-center gap-2">
                <span class="material-symbols-outlined text-[18px]">history</span> Historial de estados
              </h2>
              <app-historial-estados [idPostulacion]="postulacion()!.id" [estadoActual]="postulacion()!.estado" />
            </section>
          }

          <!-- Estado final (aprovechamiento): solo una vez aceptado -->
          @if (postulacion()!.estado === 'ACEPTADA' && auth.tienePermiso('BENEFICIARIOS_EDITAR')) {
            <section class="border-t border-outline-variant pt-6">
              <h2 class="text-sm font-bold text-primary uppercase tracking-wide mb-2">Estado final (aprovechamiento)</h2>
              <p class="text-xs text-on-surface-variant mb-4">
                Abandono se puede marcar en cualquier momento. Aprobado/Reprobado solo una vez que el programa finalice{{ programaYaFinalizo() ? '' : programaSel() ? ' (finaliza el ' + programaSel()!.fechaFin + ')' : '' }}.
              </p>
              <div class="flex flex-wrap gap-2">
                @for (e of estadosAprovechamiento; track e) {
                  <button (click)="actualizarAprovechamiento(e)"
                    [disabled]="!programaYaFinalizo() && (e === 'APROBADO' || e === 'REPROBADO')"
                    class="px-3 py-1.5 rounded-lg text-xs font-bold border transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
                    [class]="postulacion()!.estadoAprovechamiento === e ? badgeAprovechamiento(e) + ' border-transparent' : 'border-outline-variant text-on-surface-variant hover:bg-surface-low'">
                    {{ LABEL_APROVECHAMIENTO[e] }}
                  </button>
                }
              </div>
            </section>
          }
        </div>
      </div>
    }
  </div>
  `,
})
export class FichaPostulacionComponent implements OnInit {
  LABEL_APROVECHAMIENTO = LABEL_APROVECHAMIENTO;
  motivo = '';
  estadosAprovechamiento: EstadoAprovechamiento[] = ['PENDIENTE', 'ABANDONO', 'APROBADO', 'REPROBADO'];

  cargando = signal(true);
  postulacion = signal<PostulacionResponse | null>(null);
  perfil = signal<UsuarioResponse | null>(null);
  documentos = signal<DocumentoResponse[]>([]);
  programaSel = signal<ProgramaResponse | null>(null);

  readonly mensaje: Signal<string | null>;
  readonly mensajeError: Signal<boolean>;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private location: Location,
    private postulacionService: PostulacionService,
    private documentoService: DocumentoService,
    private usuarioService: UsuarioService,
    private programaService: ProgramaService,
    private toast: ToastService,
    public auth: AuthService,
  ) {
    this.mensaje = toast.mensaje;
    this.mensajeError = toast.esError;
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) { this.cargando.set(false); return; }
    this.cargar(id);
  }

  private cargar(id: number): void {
    this.cargando.set(true);
    this.postulacionService.obtenerPorId(id).subscribe({
      next: (po) => {
        this.postulacion.set(po);
        this.cargando.set(false);
        this.usuarioService.obtenerPorId(po.idUsuario).subscribe(u => this.perfil.set(u));
        this.documentoService.listarPorPostulacion(po.id).subscribe(d => this.documentos.set(d));
        this.programaService.obtenerPorId(po.idPrograma).subscribe(p => this.programaSel.set(p));
      },
      error: () => this.cargando.set(false),
    });
  }

  programaYaFinalizo(): boolean {
    return programaFinalizo(this.programaSel());
  }

  // Observar un documento obligatorio devuelve la postulación a INCOMPLETA.
  documentoRevisado(d: DocumentoResponse): void {
    this.documentos.update(l => l.map(x => x.id === d.id ? d : x));
    this.postulacionService.obtenerPorId(d.idPostulacion).subscribe(po => this.postulacion.set(po));
  }

  cambiarEstado(estado: EstadoPostulacion): void {
    const po = this.postulacion();
    if (!po) return;
    this.postulacionService.cambiarEstado(po.id, estado, this.motivo.trim() || undefined).subscribe({
      next: (actualizado) => { this.postulacion.set(actualizado); this.motivo = ''; this.notificar('Postulación actualizada a ' + actualizado.estado, false); },
      error: (err) => this.notificar(err.mensaje || 'No se pudo cambiar el estado', true),
    });
  }

  actualizarAprovechamiento(estado: EstadoAprovechamiento): void {
    const po = this.postulacion();
    if (!po) return;
    this.postulacionService.registrarAprovechamiento(po.id, estado).subscribe({
      next: (actualizado) => { this.postulacion.set(actualizado); this.notificar('Estado actualizado a ' + actualizado.estadoAprovechamiento, false); },
      error: (err) => this.notificar(err.mensaje ?? 'No se pudo actualizar el estado de aprovechamiento.', true),
    });
  }

  badge = badgePostulacion;
  badgeAprovechamiento = badgeAprovechamiento;

  volver(): void {
    this.location.back();
  }

  // Se usa desde /admin y /evaluador, con la pantalla de evaluación en rutas distintas: arma la ruta absoluta según el prefijo actual.
  irAEvaluar(): void {
    const po = this.postulacion();
    if (!po) return;
    const destino = this.router.url.startsWith('/admin') ? '/admin/evaluaciones' : '/evaluador';
    this.router.navigate([destino], { queryParams: { programa: po.idPrograma, postulacion: po.id } });
  }

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
