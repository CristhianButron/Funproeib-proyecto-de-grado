import { Component, OnInit, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CorreoService } from '../../../application/services/correo.service';
import { CriterioService } from '../../../application/services/criterio.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ResumenCorreos } from '../../../domain/models/correo.model';

/** Todo lo configurable del sistema, en el orden en que conviene dejarlo listo. */
@Component({
  selector: 'app-configuracion',
  imports: [RouterLink],
  template: `
  <div class="max-w-4xl mx-auto">
    <h1 class="text-3xl font-semibold text-tinta">Configuración</h1>
    <p class="mt-2 mb-8 text-on-surface-variant max-w-prose">Sigue este orden la primera vez. Después puedes volver a cualquier punto y cambiarlo.</p>

    <ol class="bg-white border border-outline-variant rounded-xl divide-y divide-outline-variant">
      @for (p of pasos(); track p.titulo; let i = $index) {
        <li class="p-5 sm:p-6 flex gap-4">
          <span class="w-8 h-8 rounded-full border-2 flex items-center justify-center shrink-0 text-sm font-semibold"
            [class]="p.listo ? 'border-secondary text-secondary' : 'border-outline-variant text-on-surface-variant'">
            @if (p.listo) { <span class="material-symbols-outlined text-[18px]" aria-label="Listo">check</span> } @else { {{ i + 1 }} }
          </span>
          <div class="flex-1 min-w-0 flex items-start justify-between gap-4 flex-wrap">
            <div class="flex-1 min-w-[15rem]">
              <h2 class="text-lg font-semibold leading-8">{{ p.titulo }}</h2>
              <p class="text-on-surface-variant max-w-prose">{{ p.explicacion }}</p>
              @if (p.situacion) { <p class="mt-1 font-semibold">{{ p.situacion }}</p> }
            </div>
            <a [routerLink]="p.ruta" class="px-4 py-2 rounded-lg font-semibold transition-colors"
              [class]="p.siguiente ? 'bg-primary text-white hover:bg-primary-dark' : 'border border-outline-variant text-primary hover:bg-primary-fixed'">{{ p.accion }}</a>
          </div>
        </li>
      }
    </ol>
    @if (error()) { <p class="mt-4 text-error">No se pudo comprobar el estado de algunos puntos. Actualiza la página para reintentar.</p> }

    <h2 class="mt-10 mb-3 text-xl font-semibold">También puedes ajustar</h2>
    <ul class="grid sm:grid-cols-2 gap-x-8 gap-y-4">
      <li><a routerLink="/admin/correos" class="text-primary font-semibold hover:underline">Correos</a><p class="text-on-surface-variant">{{ textoCorreos() }}</p></li>
      <li><a routerLink="/admin/lista-negra" class="text-primary font-semibold hover:underline">Lista negra</a><p class="text-on-surface-variant">Personas que no pueden postular.</p></li>
    </ul>
  </div>
  `,
})
export class ConfiguracionComponent implements OnInit {
  criterios = signal<number | null>(null);
  evaluadores = signal<number | null>(null);
  programas = signal<number | null>(null);
  abiertos = signal(0);
  correos = signal<ResumenCorreos | null>(null);
  error = signal(false);

  pasos = computed(() => {
    const [criterios, evaluadores, programas] = [this.criterios(), this.evaluadores(), this.programas()];
    const lista = [
      { titulo: 'Criterios de evaluación', explicacion: 'Con qué se califica a cada postulante. Son los mismos para todos los programas.',
        situacion: criterios === null ? '' : criterios === 0 ? 'Todavía no hay criterios activos.' : `${criterios} ${criterios === 1 ? 'criterio activo' : 'criterios activos'}.`,
        listo: !!criterios, accion: criterios ? 'Cambiar' : 'Definir', ruta: ['/admin/configuracion/criterios'], siguiente: false },
      { titulo: 'Equipo y permisos', explicacion: 'Crea las cuentas de quienes evalúan y decide qué puede ver o cambiar cada una.',
        situacion: evaluadores === null ? '' : evaluadores === 0 ? 'Todavía no hay evaluadores: por ahora solo tú puedes calificar.' : `${evaluadores} ${evaluadores === 1 ? 'evaluador' : 'evaluadores'}.`,
        listo: !!evaluadores, accion: evaluadores ? 'Administrar' : 'Crear cuentas', ruta: ['/admin/usuarios'], siguiente: false },
      { titulo: 'Programas', explicacion: 'Fechas, documentos, preguntas y evaluadores de cada convocatoria. Te guiamos paso a paso y puedes copiar uno anterior.',
        situacion: programas === null ? '' : programas === 0 ? 'Todavía no hay programas.' : `${programas} ${programas === 1 ? 'programa' : 'programas'}, ${this.abiertos()} ${this.abiertos() === 1 ? 'recibe' : 'reciben'} postulaciones.`,
        listo: !!programas, accion: programas ? 'Ver programas' : 'Crear el primero', ruta: programas ? ['/admin/programas'] : ['/admin/programas/nuevo'], siguiente: false },
    ];
    // Se destaca solo el primer punto que falta, para que siempre haya un único próximo paso.
    const cargado = criterios !== null && evaluadores !== null && programas !== null;
    const primero = cargado ? lista.find(p => !p.listo) : undefined;
    if (primero) primero.siguiente = true;
    return lista;
  });

  textoCorreos = computed(() => {
    const c = this.correos();
    if (!c) return 'Avisos enviados y fallidos.';
    if (c.SIMULADO > 0 && c.ENVIADO === 0) return 'El envío real parece desactivado: hay correos simulados. Se activa en el servidor.';
    return `${c.ENVIADO} enviados, ${c.PENDIENTE} pendientes, ${c.FALLIDO} fallidos.`;
  });

  constructor(private criterioService: CriterioService, private usuarioService: UsuarioService,
    private programaService: ProgramaService, private correoService: CorreoService) {}

  ngOnInit(): void {
    const error = () => this.error.set(true);
    this.criterioService.listarTodos().subscribe({ next: c => this.criterios.set(c.filter(x => x.activo).length), error });
    this.usuarioService.listarTodos().subscribe({ next: u => this.evaluadores.set(u.filter(x => x.rol === 'EVALUADOR' && x.activo).length), error });
    this.programaService.listarTodos().subscribe({
      next: p => { this.programas.set(p.length); this.abiertos.set(p.filter(x => x.estado === 'ABIERTO').length); }, error,
    });
    this.correoService.resumen().subscribe({ next: c => this.correos.set(c), error });
  }
}
