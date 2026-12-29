import { Component, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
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

type SeccionId = 'datos' | 'descripcion' | 'requisitos' | 'preguntas' | 'criterios' | 'evaluadores';

// Pasos, navegación y datos del programa; cada sección restante carga y guarda lo suyo en programa-form/.
@Component({
  selector: 'app-programa-form',
  imports: [RouterLink, ProgramaDatosComponent, ProgramaDescripcionComponent, ProgramaRequisitosComponent,
    ProgramaPreguntasComponent, ProgramaCriteriosComponent, ProgramaEvaluadoresComponent],
  template: `
  <div class="max-w-6xl mx-auto">
    <!-- Encabezado -->
    <div class="bg-white rounded-2xl shadow-card border border-outline-variant overflow-hidden mb-6">
      <div class="h-1.5 bg-gradient-to-r from-primary to-secondary"></div>
      <div class="p-6 flex items-center justify-between flex-wrap gap-4">
        <div class="min-w-0">
          <nav class="text-xs text-on-surface-variant mb-1.5 flex items-center gap-1">
            <a [routerLink]="rutaProgramas()" class="hover:underline hover:text-primary transition-colors">Programas de formación</a>
            <span class="material-symbols-outlined text-[14px]">chevron_right</span>
            <span class="font-semibold text-on-surface truncate">{{ idPrograma() ? (programa()?.nombre || '...') : 'Nuevo programa' }}</span>
          </nav>
          <div class="flex items-center gap-3 flex-wrap">
            <h1 class="text-2xl font-extrabold text-primary-dark">{{ idPrograma() ? 'Editar programa' : 'Nuevo programa' }}</h1>
            @if (programa(); as p) {
              <span class="px-3 py-1 rounded-full text-xs font-bold" [class]="badgeEstado(p.estado)">{{ p.estado }}</span>
            }
          </div>
        </div>
        <div class="flex items-center gap-3 shrink-0">
          <a [routerLink]="rutaProgramas()" class="px-4 py-2.5 rounded-xl font-semibold text-on-surface-variant hover:bg-surface-low transition-colors">Cancelar</a>
        </div>
      </div>
    </div>

    @if (cargando()) {
      <p class="text-on-surface-variant py-10 text-center">Cargando...</p>
    } @else {
      <div class="grid lg:grid-cols-[280px_1fr] gap-6 items-start">
        <!-- Nav lateral de secciones -->
        <nav class="bg-white rounded-2xl shadow-card border border-outline-variant p-3">
          <p class="text-xs font-bold text-on-surface-variant uppercase tracking-wide px-3 pt-1 pb-2">Secciones</p>
          <div class="space-y-1">
            @for (s of secciones; track s.id) {
              @let bloqueada = s.requiereId && !idPrograma();
              <button (click)="irASeccion(s.id)" [disabled]="bloqueada"
                class="w-full flex items-center gap-3 px-3 py-3 rounded-xl text-left transition-colors"
                [class]="seccionActiva() === s.id ? 'bg-primary text-white shadow-card' : (bloqueada ? 'opacity-50 cursor-not-allowed' : 'text-on-surface-variant hover:bg-surface-low')">
                <span class="w-9 h-9 rounded-lg flex items-center justify-center shrink-0" [class]="seccionActiva() === s.id ? 'bg-white/15' : 'bg-primary-fixed text-primary'">
                  <span class="material-symbols-outlined text-[19px]">{{ bloqueada ? 'lock' : s.icono }}</span>
                </span>
                <span class="text-sm font-semibold leading-tight">{{ s.titulo }}</span>
              </button>
            }
          </div>
          @if (!idPrograma()) {
            <p class="text-xs text-on-surface-variant px-3 pt-3 mt-2 border-t border-outline-variant leading-relaxed">
              Guarda los datos generales para habilitar requisitos, preguntas y criterios.
            </p>
          }
        </nav>

        <!-- Contenido de la sección activa -->
        <div class="bg-white rounded-2xl shadow-card border border-outline-variant p-8 min-h-[460px]">

          @switch (seccionActiva()) {
            @case ('datos') { <app-programa-datos [form]="form" [(invalidos)]="invalidos" /> }
            @case ('descripcion') { <app-programa-descripcion [form]="form" /> }
            @case ('requisitos') { <app-programa-requisitos [idPrograma]="idPrograma()!" /> }
            @case ('preguntas') { <app-programa-preguntas [idPrograma]="idPrograma()!" /> }
            @case ('criterios') { <app-programa-criterios /> }
            @case ('evaluadores') { <app-programa-evaluadores [idPrograma]="idPrograma()!" /> }
          }

          <!-- Navegación paso a paso -->
          <div class="flex items-center justify-between pt-6 mt-6 border-t border-outline-variant max-w-2xl">
            @if (indiceActual() > 0) {
              <button (click)="atras()" class="px-4 py-2.5 rounded-xl font-semibold text-on-surface-variant hover:bg-surface-low transition-colors flex items-center gap-1">
                <span class="material-symbols-outlined text-[18px]">arrow_back</span> Atrás
              </button>
            } @else {
              <span></span>
            }
            @if (esUltimaSeccion()) {
              <button (click)="finalizar()" class="px-5 py-2.5 rounded-xl font-bold bg-secondary text-white hover:opacity-90 transition-colors flex items-center gap-2 shadow-card">
                <span class="material-symbols-outlined text-[18px]">check_circle</span> Finalizar
              </button>
            } @else {
              <button (click)="continuar()" [disabled]="guardando()" class="px-5 py-2.5 rounded-xl font-bold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50 flex items-center gap-2 shadow-card">
                {{ etiquetaContinuar() }} <span class="material-symbols-outlined text-[18px]">arrow_forward</span>
              </button>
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
  private readonly todasLasSecciones: { id: SeccionId; titulo: string; icono: string; requiereId: boolean }[] = [
    { id: 'datos', titulo: 'Datos generales', icono: 'edit_note', requiereId: false },
    { id: 'descripcion', titulo: 'Descripción pública', icono: 'description', requiereId: false },
    { id: 'requisitos', titulo: 'Requisitos de documentos', icono: 'fact_check', requiereId: true },
    { id: 'preguntas', titulo: 'Preguntas de postulación', icono: 'quiz', requiereId: true },
    { id: 'criterios', titulo: 'Criterios de evaluación', icono: 'checklist', requiereId: true },
    { id: 'evaluadores', titulo: 'Evaluadores asignados', icono: 'groups', requiereId: true },
  ];
  secciones: { id: SeccionId; titulo: string; icono: string; requiereId: boolean }[] = [];
  seccionActiva = signal<SeccionId>('datos');

  idPrograma = signal<number | null>(null);
  programa = signal<ProgramaResponse | null>(null);
  cargando = signal(true);
  guardando = signal(false);

  form: ProgramaRequest = this.vacio();
  invalidos = signal<CampoRequerido[]>([]);

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private programaService: ProgramaService,
    private auth: AuthService,
    private toast: ToastService,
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
        this.cargando.set(false);
      },
      error: () => { this.notificar('No se pudo cargar el programa', true); this.cargando.set(false); },
    });
  }

  badgeEstado = badgePrograma;

  irASeccion(id: SeccionId): void {
    const s = this.secciones.find(x => x.id === id);
    if (!s || (s.requiereId && !this.idPrograma())) return;
    this.seccionActiva.set(id);
  }

  indiceActual(): number {
    return this.secciones.findIndex(s => s.id === this.seccionActiva());
  }

  esUltimaSeccion(): boolean {
    return this.indiceActual() === this.secciones.length - 1;
  }

  etiquetaContinuar(): string {
    if (this.guardando()) return 'Guardando...';
    return (this.seccionActiva() === 'datos' || this.seccionActiva() === 'descripcion') ? 'Guardar y continuar' : 'Continuar';
  }

  atras(): void {
    const anterior = this.secciones[this.indiceActual() - 1];
    if (anterior) this.seccionActiva.set(anterior.id);
  }

  continuar(): void {
    const siguiente = this.secciones[this.indiceActual() + 1];
    if (this.seccionActiva() === 'datos' || this.seccionActiva() === 'descripcion') {
      this.guardarDatos(siguiente?.id);
    } else if (siguiente) {
      this.seccionActiva.set(siguiente.id);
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
          this.notificar('Programa actualizado', false);
          if (avanzarA) this.seccionActiva.set(avanzarA);
        } else {
          this.notificar('Programa creado. Ahora completa el resto de la convocatoria.', false);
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
