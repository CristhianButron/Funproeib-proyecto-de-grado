import { Location } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DocumentoService } from '../../../application/services/documento.service';
import { ExpedienteResponse } from '../../../domain/models/documento.model';
import { badgePostulacion } from '../../shared/utils/estado-colores';
import { FechaPipe } from '../../shared/pipes/texto.pipes';
import { ExpedienteDocumentosComponent } from './expediente-documentos';

/** Todos los documentos de una persona, agrupados por programa. */
@Component({
  selector: 'app-expediente',
  imports: [FechaPipe, RouterLink, ExpedienteDocumentosComponent],
  template: `
  <div class="max-w-4xl mx-auto">
    <div class="mb-6 flex items-start justify-between gap-3 flex-wrap">
      <div class="min-w-0">
        <h1 class="text-3xl font-extrabold text-tinta break-words">Expediente{{ expediente() ? ' de ' + expediente()!.nombreCompleto : '' }}</h1>
        @if (expediente(); as e) { <p class="text-on-surface-variant">CI {{ e.ci }} · {{ e.postulaciones.length }} {{ e.postulaciones.length === 1 ? 'programa' : 'programas' }}</p> }
      </div>
      <button type="button" (click)="volver()" class="text-sm font-semibold text-on-surface-variant hover:text-primary flex items-center gap-1">
        <span class="material-symbols-outlined text-[18px]">arrow_back</span> Volver
      </button>
    </div>

    @if (error()) {
      <p class="text-error py-10 text-center">No se pudo cargar el expediente.</p>
    } @else if (!expediente()) {
      <p class="text-on-surface-variant py-10 text-center">Cargando...</p>
    } @else {
      <div class="space-y-5">
        @for (p of expediente()!.postulaciones; track p.idPostulacion) {
          <section class="bg-white rounded-xl shadow-card border border-outline-variant p-6">
            <div class="flex items-center justify-between gap-3 flex-wrap mb-4">
              <div class="min-w-0">
                <h2 class="text-lg font-semibold break-words">{{ p.nombrePrograma }}{{ p.edicion ? ' · ' + p.edicion : '' }}</h2>
                <p class="text-xs text-on-surface-variant">Postulado el {{ p.fechaPostulacion | fecha }}</p>
              </div>
              <div class="flex items-center gap-3">
                <span class="px-3 py-1 etiqueta" [class]="badge(p.estado)">{{ p.estado }}</span>
                <a [routerLink]="['../../postulaciones', p.idPostulacion]" class="text-xs font-semibold text-primary hover:underline">Ver ficha</a>
              </div>
            </div>
            <app-expediente-documentos [documentos]="p.documentos" [estadoPostulacion]="p.estado" (revisado)="cargar()" />
          </section>
        } @empty {
          <p class="text-on-surface-variant py-10 text-center">Esta persona no tiene postulaciones.</p>
        }
      </div>
    }
  </div>
  `,
})
export class ExpedienteComponent implements OnInit {
  expediente = signal<ExpedienteResponse | null>(null);
  error = signal(false);
  badge = badgePostulacion;

  constructor(private route: ActivatedRoute, private location: Location, private documentoService: DocumentoService) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.documentoService.obtenerExpediente(Number(this.route.snapshot.paramMap.get('idUsuario'))).subscribe({
      next: (e) => this.expediente.set(e),
      error: () => this.error.set(true),
    });
  }

  volver(): void {
    this.location.back();
  }
}
