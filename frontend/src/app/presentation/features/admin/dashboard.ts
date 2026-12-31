import { Component, OnInit, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CorreoService } from '../../../application/services/correo.service';
import { CriterioService } from '../../../application/services/criterio.service';
import { DocumentoService } from '../../../application/services/documento.service';
import { PostulacionService } from '../../../application/services/postulacion.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { badgePrograma } from '../../shared/utils/estado-colores';

interface Tarea { titulo: string; detalle: string; accion: string; ruta: (string | number)[]; parametros?: Record<string, string>; }

@Component({
  selector: 'app-admin-dashboard',
  imports: [RouterLink],
  template: `
  <div class="max-w-6xl mx-auto">
    <div class="mb-8 flex items-end justify-between gap-4 flex-wrap">
      <h1 class="text-3xl font-semibold text-tinta">Inicio</h1>
      <a routerLink="/admin/programas/nuevo" class="px-5 py-2.5 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors">Crear programa</a>
    </div>

    <section class="mb-10">
      <h2 class="text-xl font-semibold mb-3">Te toca a ti</h2>
      @if (tareas().length > 0) {
        <ul class="bg-white border border-outline-variant rounded-xl divide-y divide-outline-variant">
          @for (t of tareas(); track t.titulo) {
            <li class="px-5 py-4 flex items-center justify-between gap-4 flex-wrap">
              <div class="min-w-0 flex-1">
                <p class="font-semibold break-words">{{ t.titulo }}</p>
                <p class="text-sm text-on-surface-variant">{{ t.detalle }}</p>
              </div>
              <a [routerLink]="t.ruta" [queryParams]="t.parametros ?? {}" class="px-4 py-2 rounded-lg border border-primary text-primary font-semibold hover:bg-primary-fixed transition-colors">{{ t.accion }}</a>
            </li>
          }
        </ul>
      } @else if (!cargando()) {
        <p class="bg-white border border-outline-variant rounded-xl px-5 py-6 text-on-surface-variant">
          {{ incompleto() ? 'No se pudo comprobar todo lo pendiente. Actualiza la página para reintentar.' : 'No tienes nada pendiente.' }}
        </p>
      }
    </section>

    <section>
      <div class="flex items-baseline justify-between mb-3">
        <h2 class="text-xl font-semibold">Programas</h2>
        <a routerLink="/admin/programas" class="text-primary font-semibold hover:underline">Ver todos</a>
      </div>
      <p class="mb-3 text-on-surface-variant">
        @for (kpi of kpis(); track kpi.label; let ultimo = $last) {<span><b class="text-on-surface">{{ kpi.valor }}</b> {{ kpi.label }}{{ ultimo ? '' : ' · ' }}</span>}
      </p>
      <div class="bg-white border border-outline-variant rounded-xl overflow-x-auto">
        @if (cargando()) {
          <p class="p-6 text-on-surface-variant">Cargando...</p>
        } @else {
          <table class="w-full text-left">
            <thead>
              <tr class="border-b border-outline-variant text-sm text-on-surface-variant">
                <th class="px-5 py-3 font-semibold">Programa</th>
                <th class="px-5 py-3 font-semibold">Etapa</th>
                <th class="px-5 py-3 font-semibold text-right">Postulantes</th>
                <th class="px-5 py-3 font-semibold text-right">Cupos</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-outline-variant">
              @for (p of programas(); track p.id) {
                <tr class="hover:bg-surface-low transition-colors">
                  <td class="px-5 py-3"><a [routerLink]="['/admin/programas', p.id]" class="font-semibold text-primary hover:underline">{{ p.nombre }}</a>{{ p.edicion ? ' · ' + p.edicion : '' }}</td>
                  <td class="px-5 py-3"><span class="px-2 py-0.5 etiqueta" [class]="badge(p.estado)">{{ p.estado }}</span></td>
                  <td class="px-5 py-3 text-right">{{ p.totalPostulantes }}</td>
                  <td class="px-5 py-3 text-right">{{ p.cuposDisponibles }}</td>
                </tr>
              } @empty {
                <tr><td colspan="4" class="px-5 py-8 text-on-surface-variant">Todavía no hay programas. Crea el primero y te guiaremos paso a paso.</td></tr>
              }
            </tbody>
          </table>
        }
      </div>
    </section>
  </div>
  `,
})
export class AdminDashboardComponent implements OnInit {
  programas = signal<ProgramaResponse[]>([]);
  cargando = signal(true);
  pendientesIdentidad = signal<UsuarioResponse[]>([]);
  documentosPorRevisar = signal(0);
  porEvaluar = signal(0);
  porDecidir = signal(0);
  correosFallidos = signal(0);
  sinCriterios = signal(false);
  /** Alguna consulta falló: no se puede asegurar que no haya nada pendiente. */
  incompleto = signal(false);

  kpis = computed(() => {
    const cuenta = (estado: string) => this.programas().filter(p => p.estado === estado).length;
    return [
      { label: 'en borrador', valor: cuenta('BORRADOR') },
      { label: 'abiertos', valor: cuenta('ABIERTO') },
      { label: 'activos', valor: cuenta('ACTIVO') },
      { label: 'cerrados', valor: cuenta('CERRADO') },
    ];
  });

  // En orden de urgencia: primero lo que tiene a una persona esperando.
  tareas = computed<Tarea[]>(() => {
    const lista: Tarea[] = [];
    const varias = (n: number, una: string, muchas: string) => n === 1 ? `1 ${una}` : `${n} ${muchas}`;
    if (this.sinCriterios()) lista.push({ titulo: 'Definir los criterios de evaluación', detalle: 'Sin criterios activos no se puede calificar ni abrir programas.', accion: 'Definir', ruta: ['/admin/configuracion/criterios'] });
    const cuentas = this.pendientesIdentidad().length;
    if (cuentas) lista.push({ titulo: varias(cuentas, 'cuenta por verificar', 'cuentas por verificar'), detalle: 'Compara el carnet con los datos registrados.', accion: 'Verificar', ruta: cuentas === 1 ? ['/admin/usuarios', this.pendientesIdentidad()[0].id] : ['/admin/usuarios'] });
    if (this.documentosPorRevisar()) lista.push({ titulo: varias(this.documentosPorRevisar(), 'documento por revisar', 'documentos por revisar'), detalle: 'Apruébalos o indica qué debe corregirse.', accion: 'Revisar', ruta: ['/admin/documentos'], parametros: { estado: 'PENDIENTE' } });
    if (this.porEvaluar()) lista.push({ titulo: varias(this.porEvaluar(), 'postulación por evaluar', 'postulaciones por evaluar'), detalle: 'Ya entregaron todo y esperan su calificación.', accion: 'Evaluar', ruta: ['/admin/evaluaciones'] });
    if (this.porDecidir()) lista.push({ titulo: varias(this.porDecidir(), 'postulación por decidir', 'postulaciones por decidir'), detalle: 'Ya están calificadas. Falta aceptar o rechazar.', accion: 'Decidir', ruta: ['/admin/evaluaciones'] });
    if (this.correosFallidos()) lista.push({ titulo: varias(this.correosFallidos(), 'correo no se pudo enviar', 'correos no se pudieron enviar'), detalle: 'El sistema ya no los reintentará solo.', accion: 'Revisar', ruta: ['/admin/correos'] });
    for (const p of this.programas().filter(x => x.estado === 'BORRADOR')) {
      lista.push({ titulo: `Terminar de configurar «${p.nombre}»${p.edicion ? ' ' + p.edicion : ''}`, detalle: 'Está en borrador: todavía no recibe postulaciones.', accion: 'Continuar', ruta: ['/admin/programas', p.id], parametros: { paso: 'revision' } });
    }
    return lista;
  });

  badge = badgePrograma;

  constructor(
    private programaService: ProgramaService,
    private usuarioService: UsuarioService,
    private postulacionService: PostulacionService,
    private criterioService: CriterioService,
    private correoService: CorreoService,
    private documentoService: DocumentoService,
  ) {}

  ngOnInit(): void {
    const fallo = () => this.incompleto.set(true);
    this.programaService.listarTodos().subscribe({
      next: (data) => { this.programas.set(data); this.cargando.set(false); },
      error: () => { fallo(); this.cargando.set(false); },
    });
    this.usuarioService.listarPendientesIdentidad().subscribe({ next: (d) => this.pendientesIdentidad.set(d), error: fallo });
    // Solo interesa el total: se pide la página más chica.
    this.documentoService.buscar({ estado: 'PENDIENTE' }, 0, 1).subscribe({ next: (p) => this.documentosPorRevisar.set(p.totalElementos), error: fallo });
    this.postulacionService.listarPorEstado('PENDIENTE').subscribe({ next: (d) => this.porEvaluar.set(d.length), error: fallo });
    this.postulacionService.listarPorEstado('EVALUADA').subscribe({ next: (d) => this.porDecidir.set(d.length), error: fallo });
    this.criterioService.listarTodos().subscribe({ next: (d) => this.sinCriterios.set(!d.some(c => c.activo)), error: fallo });
    this.correoService.resumen().subscribe({ next: (r) => this.correosFallidos.set(r.FALLIDO), error: fallo });
  }
}
