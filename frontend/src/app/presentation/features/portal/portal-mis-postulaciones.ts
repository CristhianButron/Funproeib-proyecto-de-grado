import { Component, OnInit, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../../application/services/auth.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { EstadoPostulacion, PostulacionResponse } from '../../../domain/models/postulacion.model';
import { MiPrograma } from '../../../domain/models/seguimiento.model';
import { yaRealizado } from '../../../domain/rules/mi-programa';
import { FechaPipe } from '../../shared/pipes/texto.pipes';

import { MiProgramaComponent } from './mi-programa';

const QUE_SIGUE: Record<EstadoPostulacion, string> = {
  INCOMPLETA: 'Te falta completarla', PENDIENTE: 'Entregada. Espera la evaluación', EVALUADA: 'Evaluada. Espera la decisión',
  ACEPTADA: '', RECHAZADA: 'No fue aceptada', BLOQUEADA: 'No puede continuar',
};

@Component({
  selector: 'app-portal-mis-postulaciones',
  imports: [FechaPipe, RouterLink, MiProgramaComponent],
  template: `
  <div class="max-w-4xl mx-auto">
    @if (cargando()) {
      <p class="text-on-surface-variant py-10">Cargando...</p>
    } @else if (error()) {
      <p class="text-error py-10" role="alert">No se pudo cargar tu información. Actualiza la página para reintentar.</p>
    } @else if (postulaciones().length === 0) {
      <h1 class="text-3xl font-semibold text-tinta">Mis postulaciones</h1>
      <p class="mt-3 text-on-surface-variant">Todavía no postulaste a ningún programa.</p>
      <a routerLink="/portal" class="inline-block mt-5 px-5 py-2.5 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors">Ver programas abiertos</a>
    } @else {
      <h1 class="text-3xl font-semibold text-tinta">Mis postulaciones</h1>

      <section class="mt-6">
        <h2 class="text-xl font-semibold mb-3">En trámite</h2>
        @if (enTramite().length > 0) {
          <ul class="bg-white border border-outline-variant rounded-xl divide-y divide-outline-variant">
            @for (po of enTramite(); track po.id) {
              <li class="px-5 py-4 flex items-center justify-between gap-4 flex-wrap">
                <div class="min-w-0 flex-1">
                  <p class="font-semibold break-words">{{ po.nombrePrograma }}</p>
                  <p class="text-on-surface-variant">{{ QUE_SIGUE[po.estado] }} · Postulaste el {{ po.fechaPostulacion | fecha }}</p>
                </div>
                <a [routerLink]="['/portal/mis-postulaciones', po.id]" [attr.aria-label]="(po.estado === 'INCOMPLETA' ? 'Completar ' : 'Ver ') + po.nombrePrograma" class="px-4 py-2 rounded-lg font-semibold transition-colors"
                  [class]="po.estado === 'INCOMPLETA' ? 'bg-primary text-white hover:bg-primary-dark' : 'border border-primary text-primary hover:bg-primary-fixed'">{{ po.estado === 'INCOMPLETA' ? 'Completar' : 'Ver' }}</a>
              </li>
            }
          </ul>
        } @else { <p class="text-on-surface-variant">No tienes postulaciones en trámite.</p> }
      </section>

      @if (enCurso().length > 0) {
        <section class="mt-10">
          <h2 class="text-xl font-semibold mb-3">Programas que curso</h2>
          <ul class="space-y-4">
            @for (p of enCurso(); track p.idPostulacion) {
              <li class="bg-white border border-outline-variant rounded-xl p-5"><app-mi-programa [programa]="p" /></li>
            }
          </ul>
        </section>
      }

      @if (noAceptadas().length > 0) {
        <section class="mt-10">
          <h2 class="text-xl font-semibold mb-3">No aceptadas</h2>
          <ul class="divide-y divide-outline-variant border-y border-outline-variant">
            @for (po of noAceptadas(); track po.id) {
              <li class="py-3 flex items-center justify-between gap-4"><span class="min-w-0 break-words">{{ po.nombrePrograma }}</span>
                <a [routerLink]="['/portal/mis-postulaciones', po.id]" [attr.aria-label]="'Ver ' + po.nombrePrograma" class="shrink-0 text-primary font-semibold hover:underline">Ver</a></li>
            }
          </ul>
        </section>
      }
    }
  </div>
  `,
})
export class PortalMisPostulacionesComponent implements OnInit {
  QUE_SIGUE = QUE_SIGUE;
  postulaciones = signal<PostulacionResponse[]>([]);
  programas = signal<MiPrograma[]>([]);
  cargando = signal(true);
  error = signal(false);

  enTramite = computed(() => this.postulaciones().filter(po => ['INCOMPLETA', 'PENDIENTE', 'EVALUADA'].includes(po.estado)));
  enCurso = computed(() => this.programas().filter(p => !yaRealizado(p)));
  noAceptadas = computed(() => this.postulaciones().filter(po => po.estado === 'RECHAZADA' || po.estado === 'BLOQUEADA'));

  constructor(private postulacionService: PostulacionService, private seguimientoService: SeguimientoService, private auth: AuthService) {}

  ngOnInit(): void {
    const idUsuario = this.auth.usuario()?.id;
    if (!idUsuario) { this.cargando.set(false); return; }
    forkJoin([this.postulacionService.listarPorUsuario(idUsuario), this.seguimientoService.misProgramas()]).subscribe({
      next: ([postulaciones, programas]) => { this.postulaciones.set(postulaciones); this.programas.set(programas); this.cargando.set(false); },
      error: () => { this.error.set(true); this.cargando.set(false); },
    });
  }
}
