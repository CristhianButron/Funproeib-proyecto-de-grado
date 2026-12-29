import { Component, OnInit, Signal, signal } from '@angular/core';
import { Location } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { ToastService } from '../../shared/services/toast.service';
import { AuthService } from '../../../application/services/auth.service';
import { PostulacionResponse, EstadoAprovechamiento } from '../../../domain/models/postulacion.model';
import { DocumentoResponse } from '../../../domain/models/documento.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { badgeAprovechamiento } from '../../shared/utils/estado-colores';
import { SeguimientoModulosComponent } from './seguimiento-modulos';
import { TrayectoriaComponent } from './trayectoria';
import { programaFinalizo } from '../../../domain/rules/fechas';
import { ExpedienteDocumentosComponent } from './expediente-documentos';

const LABEL_APROVECHAMIENTO: Record<EstadoAprovechamiento, string> = {
  PENDIENTE: 'Pendiente', APROBADO: 'Aprobado', REPROBADO: 'Reprobado', ABANDONO: 'Abandono',
};

// Ficha de beneficiario (postulación ya ACEPTADA): página separada, no tiene sentido mostrar "cambiar estado de la postulación".
@Component({
  selector: 'app-ficha-beneficiario',
  imports: [RouterLink, SeguimientoModulosComponent, TrayectoriaComponent, ExpedienteDocumentosComponent],
  template: `
  <div class="max-w-4xl mx-auto">
    <div class="mb-4 flex items-center justify-between flex-wrap gap-2">
      <nav class="flex items-center gap-1.5 text-sm min-w-0" aria-label="Ruta de navegación">
        <a routerLink="../../beneficiarios" class="font-semibold text-on-surface-variant hover:text-secondary transition-colors">Beneficiarios</a>
        <span class="material-symbols-outlined text-[16px] text-on-surface-variant">chevron_right</span>
        <span class="font-semibold text-on-surface truncate">{{ perfil()?.nombreCompleto || 'Ficha' }}</span>
      </nav>
      <button (click)="volver()" class="text-sm font-semibold text-on-surface-variant hover:text-secondary flex items-center gap-1 shrink-0">
        <span class="material-symbols-outlined text-[18px]">arrow_back</span> Volver
      </button>
    </div>

    @if (cargando()) {
      <p class="text-on-surface-variant py-10 text-center">Cargando...</p>
    } @else if (!postulacion()) {
      <div class="bg-white rounded-xl border border-outline-variant p-10 text-center text-on-surface-variant">
        No se encontró el beneficiario.
      </div>
    } @else {
      <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden">
        <div class="bg-secondary text-white px-6 py-5 flex items-center justify-between flex-wrap gap-3">
          <div class="min-w-0">
            <h1 class="font-bold text-xl flex items-center gap-2 truncate"><span class="material-symbols-outlined">verified</span> {{ perfil()?.nombreCompleto }}</h1>
            <p class="text-secondary-light text-sm mt-1">{{ postulacion()!.nombrePrograma }} · Postulado el {{ postulacion()!.fechaPostulacion }}</p>
          </div>
          <span class="px-3 py-1 rounded-full text-xs font-bold bg-white/20 shrink-0">BENEFICIARIO</span>
        </div>

        <div class="p-6 space-y-8">
          <!-- Datos personales -->
          @if (perfil(); as u) {
            <section>
              <h2 class="text-sm font-bold text-secondary uppercase tracking-wide mb-4">Datos personales</h2>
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

          <section class="border-t border-outline-variant pt-6">
            <h2 class="text-sm font-bold text-secondary uppercase tracking-wide mb-4">Avance por módulo</h2>
            <app-seguimiento-modulos [idPostulacion]="postulacion()!.id" [puedeEditar]="auth.tienePermiso('BENEFICIARIOS_EDITAR')" (registrado)="historial.cargar()" />
          </section>

          <section class="border-t border-outline-variant pt-6">
            <h2 class="text-sm font-bold text-secondary uppercase tracking-wide mb-4">Historial de programas</h2>
            <app-trayectoria #historial [idUsuario]="postulacion()!.idUsuario" [idPostulacion]="postulacion()!.id" />
          </section>

          <!-- Documentos -->
          <section class="border-t border-outline-variant pt-6">
            <div class="flex items-center justify-between gap-3 mb-4">
              <h2 class="text-sm font-bold text-secondary uppercase tracking-wide flex items-center gap-2">
                <span class="material-symbols-outlined text-[18px]">folder</span> Documentos
              </h2>
              @if (auth.tienePermiso('POSTULANTES_VER') || auth.tienePermiso('BENEFICIARIOS_VER')) {
                <a [routerLink]="['../../expediente', postulacion()!.idUsuario]" class="text-xs font-semibold text-primary hover:underline">Ver expediente completo</a>
              }
            </div>
            <app-expediente-documentos [documentos]="documentos()" [estadoPostulacion]="postulacion()!.estado" [historialAbierto]="true" (revisado)="documentoRevisado($event)" />
          </section>

          <!-- Estado final (aprovechamiento) -->
          @if (auth.tienePermiso('BENEFICIARIOS_EDITAR')) {
            <section class="border-t border-outline-variant pt-6">
              <h2 class="text-sm font-bold text-secondary uppercase tracking-wide mb-2">Estado final (aprovechamiento)</h2>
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
export class FichaBeneficiarioComponent implements OnInit {
  LABEL_APROVECHAMIENTO = LABEL_APROVECHAMIENTO;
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
    // Suscrito y no una sola lectura: desde el historial se pasa a otra ficha sin salir de esta pantalla.
    this.route.paramMap.subscribe(params => {
      const id = Number(params.get('id'));
      if (!id) { this.cargando.set(false); return; }
      this.cargar(id);
    });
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

  actualizarAprovechamiento(estado: EstadoAprovechamiento): void {
    const po = this.postulacion();
    if (!po) return;
    this.postulacionService.registrarAprovechamiento(po.id, estado).subscribe({
      next: (actualizado) => { this.postulacion.set(actualizado); this.notificar('Estado actualizado a ' + actualizado.estadoAprovechamiento, false); },
      error: (err) => this.notificar(err.mensaje ?? 'No se pudo actualizar el estado de aprovechamiento.', true),
    });
  }

  badgeAprovechamiento = badgeAprovechamiento;

  volver(): void {
    this.location.back();
  }

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
