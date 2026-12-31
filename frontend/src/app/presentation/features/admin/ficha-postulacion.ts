import { Component, OnInit, computed, signal } from '@angular/core';
import { Location } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { AuthService } from '../../../application/services/auth.service';
import { ToastService } from '../../shared/services/toast.service';
import { PostulacionResponse, EstadoPostulacion } from '../../../domain/models/postulacion.model';
import { DocumentoResponse } from '../../../domain/models/documento.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { badgePostulacion } from '../../shared/utils/estado-colores';
import { FormsModule } from '@angular/forms';
import { HistorialEstadosComponent } from './historial-estados';
import { FechaPipe, LegiblePipe } from '../../shared/pipes/texto.pipes';
import { Pestana, PestanasComponent, pestanaActiva } from '../../shared/components/pestanas.component';
import { DatosPersonaComponent } from './datos-persona';
import { ExpedienteDocumentosComponent } from './expediente-documentos';
import { ResultadoProgramaComponent } from './resultado-programa';

// Ficha de postulación (página propia); una vez ACEPTADA, "Beneficiarios" apunta a FichaBeneficiarioComponent en vez de acá.
@Component({
  selector: 'app-ficha-postulacion',
  imports: [FechaPipe, LegiblePipe, FormsModule, RouterLink, PestanasComponent, HistorialEstadosComponent, ExpedienteDocumentosComponent, DatosPersonaComponent, ResultadoProgramaComponent],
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
            <p class="text-primary-light text-sm mt-1">{{ postulacion()!.nombrePrograma }} · Postulado el {{ postulacion()!.fechaPostulacion | fecha }}</p>
          </div>
          <div class="flex items-center gap-3 shrink-0">
            <span class="px-3 py-1 etiqueta bg-white/20">{{ postulacion()!.estado | legible }}</span>
            <button (click)="irAEvaluar()" class="px-4 py-2 rounded-lg bg-white text-primary font-bold hover:bg-surface-low transition-colors flex items-center gap-1.5 text-sm">
              <span class="material-symbols-outlined text-[18px]">fact_check</span> Evaluar
            </button>
          </div>
        </div>

        <app-pestanas [pestanas]="pestanas()" [activa]="activa()" />
        @if (postulacion(); as po) {
          <div class="p-6 min-h-64">
            @switch (activa()) {
              @case ('estado') {
                <p class="flex items-center gap-2">Estado actual: <span class="px-3 py-1 etiqueta" [class]="badge(po.estado)">{{ po.estado | legible }}</span></p>
                @if (auth.tienePermiso('POSTULANTES_EDITAR') && po.decisionesPosibles.length) {
                  <p class="mt-6 mb-3 font-semibold">Cambiar a</p>
                  <input [(ngModel)]="motivo" maxlength="500" placeholder="Motivo (opcional, queda en el historial)" aria-label="Motivo del cambio"
                    class="block w-full max-w-xl mb-3 px-3 py-2 rounded-lg border border-outline-variant outline-none focus:border-primary" />
                  <div class="flex flex-wrap gap-2">
                    @for (e of po.decisionesPosibles; track e) {
                      <button type="button" (click)="cambiarEstado(e)"
                        class="px-4 py-2 rounded-lg font-semibold border border-primary text-primary hover:bg-primary-fixed transition-colors">{{ e | legible }}</button>
                    }
                  </div>
                }
                <!-- Mismos permisos que exige el servidor -->
                @if (auth.tienePermiso('POSTULANTES_VER') || auth.tienePermiso('EVALUACIONES_VER')) {
                  <h2 class="mt-8 mb-3 font-semibold">Último cambio</h2>
                  <app-historial-estados [idPostulacion]="po.id" [estadoActual]="po.estado" />
                }
              }
              @case ('documentos') {
                @if (auth.tienePermiso('POSTULANTES_VER') || auth.tienePermiso('BENEFICIARIOS_VER')) {
                  <p class="mb-4"><a [routerLink]="['../../expediente', po.idUsuario]" class="font-semibold text-primary hover:underline">Ver los documentos de todas sus postulaciones</a></p>
                }
                <app-expediente-documentos [documentos]="documentos()" [estadoPostulacion]="po.estado" (revisado)="documentoRevisado($event)" />
              }
              @case ('datos') {
                @if (perfil(); as u) { <app-datos-persona [persona]="u" /> } @else { <p class="text-on-surface-variant">Cargando...</p> }
              }
              @case ('resultado') { <app-resultado-programa [postulacion]="po" [programa]="programaSel()" (actualizado)="postulacion.set($event)" /> }
            }
          </div>
        }
      </div>
    }
  </div>
  `,
})
export class FichaPostulacionComponent implements OnInit {
  motivo = '';

  cargando = signal(true);
  postulacion = signal<PostulacionResponse | null>(null);
  perfil = signal<UsuarioResponse | null>(null);
  documentos = signal<DocumentoResponse[]>([]);
  programaSel = signal<ProgramaResponse | null>(null);

  readonly pestanas = computed<Pestana[]>(() => [
    { id: 'estado', titulo: 'Estado' },
    { id: 'documentos', titulo: 'Documentos' },
    { id: 'datos', titulo: 'Datos personales' },
    ...(this.postulacion()?.estado === 'ACEPTADA' && this.auth.tienePermiso('BENEFICIARIOS_EDITAR')
      ? [{ id: 'resultado', titulo: 'Resultado' }] : []),
  ]);
  readonly activa = pestanaActiva(this.pestanas);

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
  ) {}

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

  badge = badgePostulacion;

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
