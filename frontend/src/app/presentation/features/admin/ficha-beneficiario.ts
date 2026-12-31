import { Component, OnInit, signal } from '@angular/core';
import { Location } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { AuthService } from '../../../application/services/auth.service';
import { PostulacionResponse } from '../../../domain/models/postulacion.model';
import { DocumentoResponse } from '../../../domain/models/documento.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { SeguimientoModulosComponent } from './seguimiento-modulos';
import { TrayectoriaComponent } from './trayectoria';
import { FechaPipe } from '../../shared/pipes/texto.pipes';
import { Pestana, PestanasComponent, pestanaActiva } from '../../shared/components/pestanas.component';
import { DatosPersonaComponent } from './datos-persona';
import { ExpedienteDocumentosComponent } from './expediente-documentos';
import { ResultadoProgramaComponent } from './resultado-programa';

// Ficha de beneficiario (postulación ya ACEPTADA): página separada, no tiene sentido mostrar "cambiar estado de la postulación".
@Component({
  selector: 'app-ficha-beneficiario',
  imports: [FechaPipe, RouterLink, PestanasComponent, SeguimientoModulosComponent, ResultadoProgramaComponent, ExpedienteDocumentosComponent, DatosPersonaComponent, TrayectoriaComponent],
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
            <p class="text-secondary-light text-sm mt-1">{{ postulacion()!.nombrePrograma }} · Postulado el {{ postulacion()!.fechaPostulacion | fecha }}</p>
          </div>
          <span class="px-3 py-1 etiqueta bg-white/20 shrink-0">BENEFICIARIO</span>
        </div>

        <app-pestanas [pestanas]="pestanas()" [activa]="activa()" />
        @if (postulacion(); as po) {
          <div class="p-6 min-h-64">
            @switch (activa()) {
              @case ('avance') { <app-seguimiento-modulos [idPostulacion]="po.id" [puedeEditar]="auth.tienePermiso('BENEFICIARIOS_EDITAR')" /> }
              @case ('resultado') { <app-resultado-programa [postulacion]="po" [programa]="programaSel()" (actualizado)="postulacion.set($event)" /> }
              @case ('documentos') {
                @if (auth.tienePermiso('POSTULANTES_VER') || auth.tienePermiso('BENEFICIARIOS_VER')) {
                  <p class="mb-4"><a [routerLink]="['../../expediente', po.idUsuario]" class="font-semibold text-primary hover:underline">Ver los documentos de todas sus postulaciones</a></p>
                }
                <app-expediente-documentos [documentos]="documentos()" [estadoPostulacion]="po.estado" (revisado)="documentoRevisado($event)" />
              }
              @case ('datos') {
                @if (perfil(); as u) { <app-datos-persona [persona]="u" /> } @else { <p class="text-on-surface-variant">Cargando...</p> }
              }
              @case ('programas') { <app-trayectoria [idUsuario]="po.idUsuario" [idPostulacion]="po.id" /> }
            }
          </div>
        }
      </div>
    }
  </div>
  `,
})
export class FichaBeneficiarioComponent implements OnInit {
  readonly pestanas = signal<Pestana[]>([
    { id: 'avance', titulo: 'Módulos' },
    { id: 'resultado', titulo: 'Resultado' },
    { id: 'documentos', titulo: 'Documentos' },
    { id: 'datos', titulo: 'Datos personales' },
    { id: 'programas', titulo: 'Sus programas' },
  ]);
  readonly activa = pestanaActiva(this.pestanas);

  cargando = signal(true);
  postulacion = signal<PostulacionResponse | null>(null);
  perfil = signal<UsuarioResponse | null>(null);
  documentos = signal<DocumentoResponse[]>([]);
  programaSel = signal<ProgramaResponse | null>(null);

  constructor(
    private route: ActivatedRoute,
    private location: Location,
    private postulacionService: PostulacionService,
    private documentoService: DocumentoService,
    private usuarioService: UsuarioService,
    private programaService: ProgramaService,
    public auth: AuthService,
  ) {}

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

  // Observar un documento obligatorio devuelve la postulación a INCOMPLETA.
  documentoRevisado(d: DocumentoResponse): void {
    this.documentos.update(l => l.map(x => x.id === d.id ? d : x));
    this.postulacionService.obtenerPorId(d.idPostulacion).subscribe(po => this.postulacion.set(po));
  }

  volver(): void {
    this.location.back();
  }
}
