import { Component, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SeguimientoService } from '../../../application/services/seguimiento.service';
import { MiPrograma } from '../../../domain/models/seguimiento.model';
import { yaRealizado } from '../../../domain/rules/mi-programa';
import { MiProgramaComponent } from './mi-programa';

@Component({
  selector: 'app-portal-programas-realizados',
  imports: [RouterLink, MiProgramaComponent],
  template: `
  <div class="max-w-4xl mx-auto">
    <h1 class="text-3xl font-semibold text-tinta">Programas realizados</h1>
    @if (cargando()) {
      <p class="mt-3 text-on-surface-variant">Cargando...</p>
    } @else if (error()) {
      <p class="mt-3 text-error" role="alert">No se pudieron cargar tus programas. Actualiza la página para reintentar.</p>
    } @else if (programas().length === 0) {
      <p class="mt-3 text-on-surface-variant">Todavía no terminaste ningún programa. Los que cursas ahora están en <a routerLink="/portal/mis-postulaciones" class="text-primary font-semibold hover:underline">Mis postulaciones</a>.</p>
    } @else {
      <ul class="mt-6 space-y-4">
        @for (p of programas(); track p.idPostulacion) {
          <li class="bg-white border border-outline-variant rounded-xl p-5"><app-mi-programa [programa]="p" /></li>
        }
      </ul>
    }
  </div>
  `,
})
export class PortalProgramasRealizadosComponent implements OnInit {
  programas = signal<MiPrograma[]>([]);
  cargando = signal(true);
  error = signal(false);

  constructor(private seguimientoService: SeguimientoService) {}

  ngOnInit(): void {
    this.seguimientoService.misProgramas().subscribe({
      next: programas => { this.programas.set(programas.filter(yaRealizado)); this.cargando.set(false); },
      error: () => { this.error.set(true); this.cargando.set(false); },
    });
  }
}
