import { Component, OnInit, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { CorreoService } from '../../../application/services/correo.service';
import { CriterioService } from '../../../application/services/criterio.service';
import { ListaNegraService } from '../../../application/services/listanegra.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ResumenCorreos } from '../../../domain/models/correo.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';

const contar = (n: number, uno: string, varios: string) => `${n} ${n === 1 ? uno : varios}`;

/** Lo que se ajusta de vez en cuando, fuera del trabajo diario. */
@Component({
  selector: 'app-configuracion',
  imports: [RouterLink],
  template: `
  <div class="max-w-3xl mx-auto">
    <h1 class="mb-6 text-3xl font-semibold text-tinta">Configuración</h1>
    <ul class="bg-white border border-outline-variant rounded-xl divide-y divide-outline-variant overflow-hidden">
      @for (a of apartados(); track a.titulo) {
        <li>
          <a [routerLink]="a.ruta" class="px-5 py-4 flex items-center justify-between gap-4 hover:bg-surface-low transition-colors">
            <span class="min-w-0">
              <span class="block font-semibold text-primary">{{ a.titulo }}</span>
              <span class="block text-on-surface-variant">{{ a.explicacion }}</span>
            </span>
            <span class="shrink-0 text-right text-sm" [class]="a.atencion ? 'font-semibold text-error' : 'text-on-surface-variant'">{{ a.situacion }}</span>
          </a>
        </li>
      }
    </ul>
    @if (error()) { <p class="mt-4 text-error">No se pudieron cargar algunas cantidades. Actualiza la página para reintentar.</p> }
  </div>
  `,
})
export class ConfiguracionComponent implements OnInit {
  criterios = signal<number | null>(null);
  usuarios = signal<UsuarioResponse[] | null>(null);
  porVerificar = signal(0);
  correos = signal<ResumenCorreos | null>(null);
  bloqueados = signal<number | null>(null);
  error = signal(false);

  apartados = computed(() => {
    const [criterios, usuarios, porVerificar, correos, bloqueados] = [this.criterios(), this.usuarios(), this.porVerificar(), this.correos(), this.bloqueados()];
    return [
      { titulo: 'Criterios de evaluación', explicacion: 'Con qué se califica a cada postulante, en todos los programas.', ruta: '/admin/configuracion/criterios',
        situacion: criterios === null ? '' : criterios === 0 ? 'Falta definirlos' : contar(criterios, 'activo', 'activos'), atencion: criterios === 0 },
      { titulo: 'Usuarios', explicacion: 'Cuentas, permisos del equipo y verificación de identidad.', ruta: '/admin/usuarios',
        situacion: porVerificar ? `${porVerificar} por verificar` : usuarios === null ? '' : contar(usuarios.length, 'cuenta', 'cuentas'), atencion: porVerificar > 0 },
      { titulo: 'Correos', explicacion: 'Avisos enviados, pendientes y fallidos.', ruta: '/admin/correos',
        situacion: correos === null ? '' : correos.FALLIDO ? contar(correos.FALLIDO, 'fallido', 'fallidos')
          : correos.SIMULADO && !correos.ENVIADO ? 'Envío desactivado en el servidor' : contar(correos.ENVIADO, 'enviado', 'enviados'), atencion: !!correos?.FALLIDO },
      { titulo: 'Lista negra', explicacion: 'Personas que no pueden postular.', ruta: '/admin/lista-negra',
        situacion: bloqueados === null ? '' : bloqueados === 0 ? 'Nadie' : contar(bloqueados, 'persona', 'personas'), atencion: false },
    ];
  });

  constructor(private criterioService: CriterioService, private usuarioService: UsuarioService,
    private correoService: CorreoService, private listaNegraService: ListaNegraService) {}

  ngOnInit(): void {
    this.cargar(this.criterioService.listarTodos(), c => this.criterios.set(c.filter(x => x.activo).length));
    this.cargar(this.usuarioService.listarTodos(), u => this.usuarios.set(u));
    this.cargar(this.usuarioService.listarPendientesIdentidad(), u => this.porVerificar.set(u.length));
    this.cargar(this.correoService.resumen(), c => this.correos.set(c));
    this.cargar(this.listaNegraService.listarActivos(), l => this.bloqueados.set(l.length));
  }

  private cargar<T>(datos: Observable<T>, usar: (d: T) => void): void {
    datos.subscribe({ next: usar, error: () => this.error.set(true) });
  }
}
