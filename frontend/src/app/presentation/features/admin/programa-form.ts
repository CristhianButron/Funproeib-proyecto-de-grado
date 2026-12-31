import { Component, OnInit, computed, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin, map, of } from 'rxjs';
import { CriterioService } from '../../../application/services/criterio.service';
import { PreguntaService } from '../../../application/services/pregunta.service';
import { ReqDocumentoService } from '../../../application/services/reqdoc.service';
import { ProgramaService } from '../../../application/services/programa.service';
import { AuthService } from '../../../application/services/auth.service';
import { ToastService } from '../../shared/services/toast.service';
import { ProgramaResponse, ProgramaRequest } from '../../../domain/models/programa.model';
import { badgePrograma } from '../../shared/utils/estado-colores';
import { CampoRequerido, ProgramaDatosComponent, camposInvalidos } from './programa-form/datos';
import { ProgramaDescripcionComponent } from './programa-form/descripcion';
import { ProgramaRequisitosComponent } from './programa-form/requisitos';
import { ProgramaPreguntasComponent } from './programa-form/preguntas';
import { ProgramaCriteriosComponent } from './programa-form/criterios';
import { ProgramaEvaluadoresComponent } from './programa-form/evaluadores';
import { ProgramaRevisionComponent } from './programa-form/revision';
import { EstadoPaso, PasoConfiguracion, RevisionPaso, revisarConfiguracion } from '../../../domain/rules/configuracion-programa';

type SeccionId = PasoConfiguracion | 'revision';
interface Seccion { id: SeccionId; titulo: string; ayuda: string; requiereId: boolean; }

// Guía de configuración: orden de los pasos, avance y datos del programa; cada paso carga y guarda lo suyo en programa-form/.
@Component({
  selector: 'app-programa-form',
  imports: [RouterLink, ProgramaDatosComponent, ProgramaDescripcionComponent, ProgramaRequisitosComponent,
    ProgramaPreguntasComponent, ProgramaCriteriosComponent, ProgramaEvaluadoresComponent, ProgramaRevisionComponent],
  template: `
  <div class="max-w-6xl mx-auto">
    <a [routerLink]="rutaProgramas()" class="text-primary font-semibold hover:underline">Programas</a>
    <div class="mt-1 mb-6 flex items-baseline justify-between gap-4 flex-wrap">
      <h1 class="text-3xl font-semibold text-tinta">{{ idPrograma() ? (programa()?.nombre || '...') : 'Nuevo programa' }}</h1>
      @if (programa(); as p) {
        <p class="text-on-surface-variant">
          <span class="px-2 py-0.5 etiqueta" [class]="badgeEstado(p.estado)">{{ p.estado }}</span>
          @if (revision().length > 0) { <span class="ml-2">{{ listos() }} de {{ revision().length }} pasos listos</span> }
        </p>
      }
    </div>

    @if (cargando()) {
      <p class="text-on-surface-variant py-10">Cargando...</p>
    } @else {
      <div class="grid lg:grid-cols-[15rem_1fr] gap-6 items-start">
        <!-- En pantallas chicas la lista completa taparía el paso: se elige desde un desplegable. -->
        <label class="lg:hidden block text-sm font-semibold">Ir al paso
          <select [value]="seccionActiva()" (change)="irASeccion($any($event.target).value)" class="mt-1 block w-full px-3 py-2.5 rounded-lg border border-outline-variant bg-white text-base font-normal">
            @for (s of secciones; track s.id; let i = $index) {
              <option [value]="s.id" [selected]="seccionActiva() === s.id" [disabled]="s.requiereId && !idPrograma()">{{ i + 1 }}. {{ s.titulo }}{{ estadoDe(s.id) === 'listo' ? ' (listo)' : estadoDe(s.id) === 'falta' ? ' (falta)' : '' }}</option>
            }
          </select>
        </label>
        <nav aria-label="Pasos de configuración" class="hidden lg:block lg:sticky lg:top-24">
          <ol>
            @for (s of secciones; track s.id; let i = $index; let ultima = $last) {
              @let bloqueada = s.requiereId && !idPrograma();
              @let estado = estadoDe(s.id);
              <li class="relative pb-1">
                @if (!ultima) { <span aria-hidden="true" class="absolute left-[1.4375rem] top-10 bottom-0 w-px bg-outline-variant"></span> }
                <button type="button" (click)="irASeccion(s.id)" [disabled]="bloqueada || guardando()" [attr.aria-current]="seccionActiva() === s.id ? 'step' : null"
                  class="w-full flex items-start gap-3 px-2 py-2 rounded-lg text-left transition-colors disabled:cursor-not-allowed"
                  [class]="seccionActiva() === s.id ? 'bg-white ring-1 ring-outline-variant' : (bloqueada ? 'opacity-50' : 'hover:bg-surface-high/60')">
                  <span class="relative w-8 h-8 rounded-full flex items-center justify-center shrink-0 text-sm font-semibold border-2" [class]="claseNumero(s.id, estado)">
                    @if (estado === 'listo') { <span class="material-symbols-outlined text-[18px]" aria-hidden="true">check</span> } @else { {{ i + 1 }} }
                  </span>
                  <span class="min-w-0 pt-0.5">
                    <span class="block font-semibold leading-snug" [class.text-primary]="seccionActiva() === s.id">{{ s.titulo }}</span>
                    <span class="block text-sm leading-snug" [class]="estado === 'falta' ? 'text-error' : estado === 'recomendado' ? 'text-amber-800' : 'text-on-surface-variant'">{{ textoPaso(s, estado) }}</span>
                  </span>
                </button>
              </li>
            }
          </ol>
          @if (!idPrograma()) {
            <p class="mt-3 px-2 text-sm text-on-surface-variant leading-relaxed">Empieza por los datos generales. Al guardarlos se habilitan los demás pasos, y podrás seguir otro día: queda como borrador.</p>
          }
        </nav>

        <div class="bg-white rounded-xl border border-outline-variant p-6 sm:p-8 min-h-[28rem] flex flex-col">
          <p class="text-sm text-on-surface-variant mb-1">Paso {{ indiceActual() + 1 }} de {{ secciones.length }}</p>
          <div class="flex-1">
            @switch (seccionActiva()) {
              @case ('datos') { <app-programa-datos [form]="form" [(invalidos)]="invalidos" /> }
              @case ('descripcion') { <app-programa-descripcion [form]="form" /> }
              @case ('requisitos') { <app-programa-requisitos [idPrograma]="idPrograma()!" /> }
              @case ('preguntas') { <app-programa-preguntas [idPrograma]="idPrograma()!" /> }
              @case ('criterios') { <app-programa-criterios /> }
              @case ('evaluadores') { <app-programa-evaluadores [idPrograma]="idPrograma()!" /> }
              @case ('revision') {
                <app-programa-revision [programa]="programa()!" [pasos]="revision()" [titulos]="titulos" [error]="errorRevision()"
                  (irA)="irASeccion($event)" (actualizado)="programa.set($event)" />
              }
            }
          </div>

          <div class="flex items-center justify-between gap-3 pt-6 mt-8 border-t border-outline-variant">
            @if (indiceActual() > 0) {
              <button type="button" (click)="atras()" class="px-4 py-2.5 rounded-lg font-semibold text-on-surface-variant hover:bg-surface-low transition-colors">Atrás</button>
            } @else {
              <span></span>
            }
            @if (esUltimaSeccion()) {
              <button type="button" (click)="finalizar()" class="px-5 py-2.5 rounded-lg font-semibold text-primary border border-primary hover:bg-primary-fixed transition-colors">Volver a programas</button>
            } @else {
              <button type="button" (click)="continuar()" [disabled]="guardando()" class="px-5 py-2.5 rounded-lg font-semibold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50">{{ etiquetaContinuar() }}</button>
            }
          </div>
        </div>
      </div>
    }
  </div>
  `,
})
export class ProgramaFormComponent implements OnInit {
  // Quién entra a "Evaluadores asignados" se decide acá, no solo ocultando el botón: evita entrar a mano con ?paso=evaluadores.
  private readonly todasLasSecciones: Seccion[] = [
    { id: 'datos', titulo: 'Datos generales', ayuda: 'Nombre, fechas y cupos', requiereId: false },
    { id: 'descripcion', titulo: 'Convocatoria', ayuda: 'Lo que lee el público', requiereId: false },
    { id: 'requisitos', titulo: 'Documentos', ayuda: 'Qué archivos se piden', requiereId: true },
    { id: 'preguntas', titulo: 'Preguntas', ayuda: 'Qué se le pregunta', requiereId: true },
    { id: 'criterios', titulo: 'Criterios', ayuda: 'Con qué se califica', requiereId: true },
    { id: 'evaluadores', titulo: 'Evaluadores', ayuda: 'Quién califica', requiereId: true },
    { id: 'revision', titulo: 'Revisión y publicación', ayuda: 'Comprobar y abrir', requiereId: true },
  ];
  secciones: Seccion[] = [];
  readonly titulos = Object.fromEntries(this.todasLasSecciones.map(s => [s.id, s.titulo])) as Record<PasoConfiguracion, string>;

  revision = signal<RevisionPaso[]>([]);
  errorRevision = signal(false);
  listos = computed(() => this.revision().filter(p => p.estado === 'listo').length);
  seccionActiva = signal<SeccionId>('datos');

  idPrograma = signal<number | null>(null);
  programa = signal<ProgramaResponse | null>(null);
  cargando = signal(true);
  guardando = signal(false);

  form: ProgramaRequest = this.vacio();
  invalidos = signal<CampoRequerido[]>([]);
  /** Copia de lo último guardado, para saber si hay cambios sin guardar al pasar a otro paso. */
  private guardado = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private programaService: ProgramaService,
    private auth: AuthService,
    private toast: ToastService,
    private reqDocService: ReqDocumentoService,
    private preguntaService: PreguntaService,
    private criterioService: CriterioService,
  ) {
    this.secciones = this.auth.esAdmin()
      ? this.todasLasSecciones
      : this.todasLasSecciones.filter(s => s.id !== 'evaluadores');
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (!idParam || idParam === 'nuevo') {
      this.form = this.vacio();
      this.cargando.set(false);
      return;
    }

    const id = Number(idParam);
    this.idPrograma.set(id);

    const pasoQuery = this.route.snapshot.queryParamMap.get('paso') as SeccionId | null;
    if (pasoQuery && this.secciones.some(s => s.id === pasoQuery)) {
      this.seccionActiva.set(pasoQuery);
    }

    this.programaService.obtenerPorId(id).subscribe({
      next: (p) => {
        this.programa.set(p);
        this.form = { nombre: p.nombre, tipo: p.tipo, edicion: p.edicion ?? '', fechaInicio: p.fechaInicio, fechaFin: p.fechaFin, cuposDisponibles: p.cuposDisponibles, descripcion: p.descripcion ?? '', modulos: p.modulos.map(m => ({ ...m })) };
        this.guardado = JSON.stringify(this.form);
        this.revisar();
        this.cargando.set(false);
      },
      error: () => { this.notificar('No se pudo cargar el programa', true); this.cargando.set(false); },
    });
  }

  badgeEstado = badgePrograma;

  irASeccion(id: SeccionId): void {
    const s = this.secciones.find(x => x.id === id);
    if (!s || (s.requiereId && !this.idPrograma())) return;
    // Cambiar de paso desde la lista también guarda: nada de lo escrito se pierde por no usar "Guardar y continuar".
    if (this.idPrograma() && this.editaDatos() && JSON.stringify(this.form) !== this.guardado) {
      this.guardarDatos(id);
      return;
    }
    this.mostrar(id);
  }

  private mostrar(id: SeccionId): void {
    this.seccionActiva.set(id);
    this.revisar();
  }

  private editaDatos(): boolean {
    return this.seccionActiva() === 'datos' || this.seccionActiva() === 'descripcion';
  }

  // Se vuelve a pedir al cambiar de paso: cada uno guarda lo suyo por separado.
  private revisar(): void {
    const id = this.idPrograma();
    if (!id) return;
    forkJoin({
      requisitos: this.reqDocService.listarPorPrograma(id).pipe(map(l => l.length)),
      preguntas: this.preguntaService.listarPorPrograma(id).pipe(map(l => l.length)),
      criteriosActivos: this.criterioService.listarTodos().pipe(map(l => l.filter(c => c.activo).length)),
      evaluadores: this.auth.esAdmin() ? this.programaService.evaluadoresAsignados(id).pipe(map(l => l.length)) : of(null),
    }).subscribe({
      next: (datos) => {
        const programa = this.programa();
        if (programa) this.revision.set(revisarConfiguracion({ programa, ...datos }));
        this.errorRevision.set(false);
      },
      error: () => { this.revision.set([]); this.errorRevision.set(true); },
    });
  }

  estadoDe(id: SeccionId): EstadoPaso | undefined {
    return this.revision().find(p => p.id === id)?.estado;
  }

  textoPaso(s: Seccion, estado: EstadoPaso | undefined): string {
    return estado === 'falta' ? 'Falta completar' : estado === 'recomendado' ? 'Conviene revisar' : s.ayuda;
  }

  claseNumero(id: SeccionId, estado: EstadoPaso | undefined): string {
    if (this.seccionActiva() === id) return 'border-primary bg-primary text-white';
    if (estado === 'listo') return 'border-secondary bg-white text-secondary';
    if (estado === 'falta') return 'border-error bg-white text-error';
    if (estado === 'recomendado') return 'border-amber-500 bg-white text-amber-800';
    return 'border-outline-variant bg-white text-on-surface-variant';
  }

  indiceActual(): number {
    return this.secciones.findIndex(s => s.id === this.seccionActiva());
  }

  esUltimaSeccion(): boolean {
    return this.indiceActual() === this.secciones.length - 1;
  }

  etiquetaContinuar(): string {
    if (this.guardando()) return 'Guardando...';
    return this.editaDatos() ? 'Guardar y continuar' : 'Continuar';
  }

  atras(): void {
    const anterior = this.secciones[this.indiceActual() - 1];
    if (anterior) this.irASeccion(anterior.id);
  }

  continuar(): void {
    const siguiente = this.secciones[this.indiceActual() + 1];
    if (this.editaDatos()) {
      this.guardarDatos(siguiente?.id);
    } else if (siguiente) {
      this.mostrar(siguiente.id);
    }
  }

  finalizar(): void {
    this.router.navigate([this.rutaProgramas()]);
  }

  // Este formulario se reutiliza en /admin y /evaluador, así que no puede volver a una ruta /admin fija.
  rutaProgramas(): string {
    return (this.router.url.startsWith('/admin') ? '/admin' : '/evaluador') + '/programas';
  }

  vacio(): ProgramaRequest {
    return { nombre: '', tipo: 'DIPLOMADO', edicion: '', fechaInicio: '', fechaFin: '', cuposDisponibles: 30, descripcion: '', modulos: [] };
  }

  guardarDatos(avanzarA?: SeccionId): void {
    this.invalidos.set(camposInvalidos(this.form));
    if (this.invalidos().length) {
      this.seccionActiva.set('datos');
      return;
    }

    this.guardando.set(true);
    const id = this.idPrograma();
    const obs = id ? this.programaService.actualizar(id, this.form) : this.programaService.crear(this.form);
    obs.subscribe({
      next: (p) => {
        this.guardando.set(false);
        if (id) {
          this.programa.set(p);
          // Trae los id de los módulos recién creados: sin ellos, guardar otra vez los duplicaría como nuevos.
          this.form.modulos = p.modulos.map(m => ({ ...m }));
          this.guardado = JSON.stringify(this.form);
          this.notificar('Cambios guardados', false);
          this.mostrar(avanzarA ?? this.seccionActiva());
        } else {
          this.notificar('Borrador creado. Sigue con el próximo paso.', false);
          this.router.navigate([this.rutaProgramas(), p.id], avanzarA ? { queryParams: { paso: avanzarA } } : undefined);
        }
      },
      error: (err) => { this.guardando.set(false); this.notificar(err.mensaje || 'Error al guardar', true); },
    });
  }

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
