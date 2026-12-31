import { Component, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription } from 'rxjs';
import { ProgramaService } from '../../../application/services/programa.service';
import { ReporteService } from '../../../application/services/reporte.service';
import { UbicacionService } from '../../../application/services/ubicacion.service';
import { EstadoAprovechamiento } from '../../../domain/models/postulacion.model';
import { ProgramaResponse, TipoPrograma } from '../../../domain/models/programa.model';
import { ConfiguracionReporte, FiltroReporte, OpcionReporte, OpcionesReporte, ReporteGuardado, TablaReporte } from '../../../domain/models/reporte.model';
import { CiudadResponse, PaisResponse } from '../../../domain/models/ubicacion.model';
import { Genero, NivelEducativo } from '../../../domain/models/usuario.model';
import { hoy, programaFinalizo } from '../../../domain/rules/fechas';
import { LegiblePipe } from '../../shared/pipes/texto.pipes';
import { ConfirmDialogService } from '../../shared/services/confirm-dialog.service';
import { ToastService } from '../../shared/services/toast.service';
import { descargarExcel, textoCelda } from '../../shared/utils/excel-reporte';
import { ESTILOS_CAMPO } from './programa-form/estilos-campo';

type Paso = 'filtros' | 'contenido' | 'resultado';
type Lista = 'columnas' | 'agrupaciones' | 'indicadores';

const MAXIMO_EN_PANTALLA = 200;
const COLUMNAS_INICIALES = ['NOMBRE', 'GENERO', 'EDAD', 'CIUDAD', 'PROGRAMA', 'EDICION', 'FECHA_FIN', 'RESULTADO'];

const MODELOS: { nombre: string; explicacion: string; configuracion: Omit<ConfiguracionReporte, 'filtro'> }[] = [
  { nombre: 'Beneficiarios por programa', explicacion: 'Cuántas personas completaron cada programa.',
    configuracion: { columnas: [], agrupaciones: ['PROGRAMA'], indicadores: ['CANTIDAD', 'PORCENTAJE'] } },
  { nombre: 'Por región y resultado', explicacion: 'De qué ciudad son y cómo terminaron.',
    configuracion: { columnas: [], agrupaciones: ['CIUDAD', 'RESULTADO'], indicadores: ['CANTIDAD', 'PORCENTAJE'] } },
  { nombre: 'Lista de beneficiarios', explicacion: 'Una fila por persona, con las columnas que elijas.',
    configuracion: { columnas: COLUMNAS_INICIALES, agrupaciones: [], indicadores: [] } },
];

@Component({
  selector: 'app-reportes',
  imports: [FormsModule, LegiblePipe],
  template: `
  <div class="max-w-6xl mx-auto">
    @if (!armando()) {
      <h1 class="text-3xl font-semibold text-tinta">Reportes</h1>
      <p class="mb-8 text-on-surface-variant max-w-prose">Beneficiarios de programas ya finalizados. Elige qué mostrar, guárdalo con un nombre y vuelve a usarlo cuando lo necesites.</p>

      <h2 class="text-xl font-semibold mb-3">Reportes guardados</h2>
      @if (errorGuardados()) {
        <p class="mb-10 text-error">No se pudieron cargar los reportes guardados.</p>
      } @else if (guardados().length > 0) {
        <ul class="mb-10 bg-white border border-outline-variant rounded-xl divide-y divide-outline-variant">
          @for (r of guardados(); track r.id) {
            <li class="px-5 py-4 flex items-center justify-between gap-4 flex-wrap">
              <div class="min-w-0 flex-1">
                <button type="button" (click)="abrir(r)" class="font-semibold text-primary hover:underline text-left break-words">{{ r.nombre }}</button>
                <p class="text-sm text-on-surface-variant">{{ resumenDe(r.configuracion) }} · {{ r.compartido ? 'Compartido por ' + (r.autor || 'otra persona') : 'Solo lo ves tú' }}</p>
              </div>
              @if (r.puedeModificarse) {
                <button type="button" (click)="eliminar(r)" [attr.aria-label]="'Eliminar ' + r.nombre" class="text-sm font-semibold text-error hover:underline">Eliminar</button>
              }
            </li>
          }
        </ul>
      } @else {
        <p class="mb-10 text-on-surface-variant">Todavía no guardaste ninguno. Empieza con uno de estos y guárdalo a tu manera.</p>
      }

      <h2 class="text-xl font-semibold mb-3">Empezar uno nuevo</h2>
      <ul class="bg-white border border-outline-variant rounded-xl divide-y divide-outline-variant">
        @for (m of MODELOS; track m.nombre) {
          <li class="px-5 py-4 flex items-center justify-between gap-4 flex-wrap">
            <div class="flex-1 min-w-[14rem]"><p class="font-semibold">{{ m.nombre }}</p><p class="text-sm text-on-surface-variant">{{ m.explicacion }}</p></div>
            <button type="button" (click)="usarModelo(m)" [attr.aria-label]="'Usar ' + m.nombre" class="px-4 py-2 rounded-lg border border-primary text-primary font-semibold hover:bg-primary-fixed transition-colors">Usar</button>
          </li>
        }
        <li class="px-5 py-4 flex items-center justify-between gap-4 flex-wrap">
          <div class="flex-1 min-w-[14rem]"><p class="font-semibold">Desde cero</p><p class="text-sm text-on-surface-variant">Te guiamos: a quiénes incluir, qué mostrar y el resultado.</p></div>
          <button type="button" (click)="desdeCero()" class="px-4 py-2 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors">Armar</button>
        </li>
      </ul>
    } @else {
      <button type="button" (click)="volver()" class="text-primary font-semibold hover:underline">Reportes</button>
      <h1 class="mt-1 mb-6 text-3xl font-semibold text-tinta break-words">{{ nombre() || 'Nuevo reporte' }}</h1>

      <nav aria-label="Pasos del reporte" class="grid grid-cols-3 border border-outline-variant rounded-t-xl bg-white overflow-hidden divide-x divide-outline-variant">
        @for (p of PASOS; track p.id; let i = $index) {
          <button type="button" (click)="ir(p.id)" [attr.aria-current]="paso() === p.id ? 'step' : null"
            class="min-w-0 px-3 sm:px-5 py-3 text-left transition-colors" [class]="paso() === p.id ? 'shadow-[inset_0_-3px_0_#1d4e74]' : 'shadow-[inset_0_-1px_0_#d8dade] hover:bg-surface-low'">
            <span class="block text-sm sm:text-base font-semibold" [class.text-primary]="paso() === p.id"><span class="hidden sm:inline">{{ i + 1 }}. </span>{{ p.titulo }}</span>
            <span class="hidden sm:block text-sm text-on-surface-variant truncate">{{ p.id === 'filtros' ? textoFiltros() : p.id === 'contenido' ? resumenDe(paraEnviar()) : 'Tabla y Excel' }}</span>
          </button>
        }
      </nav>

      <div class="bg-white rounded-b-xl border border-t-0 border-outline-variant">
        <div class="p-6">
          @switch (paso()) {
            @case ('filtros') {
              <p class="mb-5 text-on-surface-variant max-w-prose">A quiénes incluir. Lo que dejes en «Todos» no filtra.</p>
              <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
                <label class="block text-sm font-semibold">Finalizó desde
                  <input type="date" class="campo mt-1 font-normal" [ngModel]="filtro().fechaDesde" (ngModelChange)="filtrar({ fechaDesde: $event || null })" /></label>
                <label class="block text-sm font-semibold">Finalizó hasta
                  <input type="date" class="campo mt-1 font-normal" [ngModel]="filtro().fechaHasta" (ngModelChange)="filtrar({ fechaHasta: $event || null })" /></label>
                <label class="block text-sm font-semibold">Tipo de programa
                  <select class="campo mt-1 font-normal" [ngModel]="filtro().tipoPrograma ?? null" (ngModelChange)="filtrar({ tipoPrograma: $event, idPrograma: null })">
                    <option [ngValue]="null">Todos</option>
                    @for (t of TIPOS; track t) { <option [ngValue]="t">{{ t | legible }}</option> }
                  </select></label>
                <label class="block text-sm font-semibold">Programa
                  <select class="campo mt-1 font-normal" [ngModel]="filtro().idPrograma ?? null" (ngModelChange)="filtrar({ idPrograma: $event })">
                    <option [ngValue]="null">Todos</option>
                    @for (p of programasFiltrados(); track p.id) { <option [ngValue]="p.id">{{ nombrePrograma(p) }}</option> }
                  </select></label>
                <label class="block text-sm font-semibold">Resultado final
                  <select class="campo mt-1 font-normal" [ngModel]="filtro().resultado ?? null" (ngModelChange)="filtrar({ resultado: $event })">
                    <option [ngValue]="null">Todos</option>
                    @for (r of RESULTADOS; track r) { <option [ngValue]="r">{{ r | legible }}</option> }
                  </select></label>
                <label class="block text-sm font-semibold">Género
                  <select class="campo mt-1 font-normal" [ngModel]="filtro().genero ?? null" (ngModelChange)="filtrar({ genero: $event })">
                    <option [ngValue]="null">Todos</option>
                    @for (g of GENEROS; track g) { <option [ngValue]="g">{{ g | legible }}</option> }
                  </select></label>
                <label class="block text-sm font-semibold">Nivel educativo
                  <select class="campo mt-1 font-normal" [ngModel]="filtro().nivelEducativo ?? null" (ngModelChange)="filtrar({ nivelEducativo: $event })">
                    <option [ngValue]="null">Todos</option>
                    @for (n of NIVELES; track n) { <option [ngValue]="n">{{ n | legible }}</option> }
                  </select></label>
                <label class="block text-sm font-semibold">País
                  <select class="campo mt-1 font-normal" [ngModel]="filtro().idPais ?? null" (ngModelChange)="elegirPais($event)">
                    <option [ngValue]="null">Todos</option>
                    @for (p of paises(); track p.id) { <option [ngValue]="p.id">{{ p.nombre }}</option> }
                  </select></label>
                <label class="block text-sm font-semibold">Ciudad
                  <select class="campo mt-1 font-normal" [disabled]="!filtro().idPais" [ngModel]="filtro().idCiudad ?? null" (ngModelChange)="filtrar({ idCiudad: $event })">
                    <option [ngValue]="null">{{ filtro().idPais ? 'Todas' : 'Elige antes un país' }}</option>
                    @for (c of ciudades(); track c.id) { <option [ngValue]="c.id">{{ c.nombre }}</option> }
                  </select></label>
              </div>
            }
            @case ('contenido') {
              <fieldset class="mb-6">
                <legend class="mb-2 font-semibold">¿Qué quieres ver?</legend>
                <div class="grid sm:grid-cols-2 gap-3">
                  <label class="flex gap-3 p-4 border rounded-lg cursor-pointer" [class]="esResumen() ? 'border-primary bg-primary-fixed' : 'border-outline-variant'">
                    <input type="radio" name="forma" [checked]="esResumen()" (change)="esResumen.set(true)" class="mt-1 accent-primary" />
                    <span><span class="block font-semibold">Un resumen</span><span class="text-sm text-on-surface-variant">Cantidades y porcentajes por grupo. No muestra datos de personas.</span></span></label>
                  <label class="flex gap-3 p-4 border rounded-lg cursor-pointer" [class]="!esResumen() ? 'border-primary bg-primary-fixed' : 'border-outline-variant'">
                    <input type="radio" name="forma" [checked]="!esResumen()" (change)="esResumen.set(false)" class="mt-1 accent-primary" />
                    <span><span class="block font-semibold">Una lista de personas</span><span class="text-sm text-on-surface-variant">Una fila por beneficiario, con las columnas que elijas.</span></span></label>
                </div>
              </fieldset>
              @if (opciones(); as o) {
                @if (esResumen()) {
                  <div class="grid sm:grid-cols-2 gap-4 mb-6">
                    <label class="block text-sm font-semibold">Agrupar por
                      <select class="campo mt-1 font-normal" [ngModel]="config().agrupaciones.at(0) ?? null" (ngModelChange)="agrupar(0, $event)">
                        <option [ngValue]="null">Elige un dato</option>
                        @for (a of o.agrupaciones; track a.clave) { <option [ngValue]="a.clave">{{ a.titulo }}</option> }
                      </select></label>
                    <label class="block text-sm font-semibold">Y dentro de cada grupo, por
                      <select class="campo mt-1 font-normal" [disabled]="!config().agrupaciones[0]" [ngModel]="config().agrupaciones.at(1) ?? null" (ngModelChange)="agrupar(1, $event)">
                        <option [ngValue]="null">Nada más</option>
                        @for (a of o.agrupaciones; track a.clave) { @if (a.clave !== config().agrupaciones[0]) { <option [ngValue]="a.clave">{{ a.titulo }}</option> } }
                      </select></label>
                  </div>
                  <fieldset>
                    <legend class="mb-2 font-semibold">Indicadores</legend>
                    @for (i of o.indicadores; track i.clave) {
                      <label class="flex items-center gap-2 py-1.5"><input type="checkbox" class="w-4 h-4 accent-primary" [checked]="elegido('indicadores', i.clave)" (change)="alternar('indicadores', i.clave)" /> {{ i.titulo }}</label>
                    }
                    <p class="mt-2 text-sm text-on-surface-variant max-w-prose">«Beneficiarios» cuenta a una persona una vez por cada programa que completó. «Personas distintas» la cuenta una sola vez.</p>
                  </fieldset>
                } @else {
                  <fieldset>
                    <legend class="mb-2 font-semibold">Columnas</legend>
                    <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-x-6">
                      @for (c of o.columnas; track c.clave) {
                        <label class="flex items-center gap-2 py-1.5"><input type="checkbox" class="w-4 h-4 accent-primary" [checked]="elegido('columnas', c.clave)" (change)="alternar('columnas', c.clave)" />
                          <span>{{ c.titulo }}@if (c.personal) { <span class="text-sm text-amber-800"> (dato personal)</span> }</span></label>
                      }
                    </div>
                  </fieldset>
                }
              } @else {
                <p class="text-on-surface-variant">{{ errorOpciones() ? 'No se pudieron cargar las opciones. Actualiza la página.' : 'Cargando opciones...' }}</p>
              }
            }
            @case ('resultado') {
              @if (generando()) {
                <p class="text-on-surface-variant" role="status">Generando el reporte...</p>
              } @else if (error()) {
                <p class="text-error" role="alert">{{ error() }}</p>
              } @else if (tabla(); as t) {
                <div class="mb-4 flex items-end justify-between gap-4 flex-wrap">
                  <p class="flex-1 min-w-[14rem]"><b>{{ t.total }} {{ t.total === 1 ? 'beneficiario' : 'beneficiarios' }}.</b>&ngsp;<span class="text-on-surface-variant">{{ textoFiltros() }}</span></p>
                  <button type="button" (click)="exportar()" [disabled]="!t.filas.length || exportando()" class="px-4 py-2 rounded-lg border border-primary text-primary font-semibold hover:bg-primary-fixed transition-colors disabled:opacity-40">{{ exportando() ? 'Generando...' : 'Descargar Excel' }}</button>
                </div>
                @if (datosPersonales().length > 0) {
                  <p class="mb-4 p-3 rounded-lg bg-amber-100 text-amber-800 text-sm">Incluye datos personales ({{ datosPersonales().join(', ') }}). Compártelo solo con quien esté autorizado.</p>
                }
                <div class="overflow-x-auto border border-outline-variant rounded-lg">
                  <table class="w-full text-left">
                    <thead><tr class="border-b border-outline-variant bg-surface-low text-sm">
                      @for (c of t.columnas; track c.clave) { <th scope="col" class="px-4 py-2.5 font-semibold" [class.text-right]="esNumero(c.tipo)">{{ c.titulo }}</th> }
                    </tr></thead>
                    <tbody class="divide-y divide-outline-variant">
                      @for (f of filasVisibles(); track $index) {
                        <tr>@for (c of t.columnas; track c.clave; let i = $index) { <td class="px-4 py-2.5" [class.text-right]="esNumero(c.tipo)">{{ textoCelda(f[i], c.tipo) }}</td> }</tr>
                      } @empty {
                        <tr><td [attr.colspan]="t.columnas.length" class="px-4 py-8 text-center text-on-surface-variant">Nadie cumple estos filtros. Prueba con un periodo más amplio.</td></tr>
                      }
                    </tbody>
                    @if (t.totales && t.filas.length) {
                      <tfoot><tr class="border-t-2 border-tinta font-semibold">
                        @for (c of t.columnas; track c.clave; let i = $index) { <td class="px-4 py-2.5" [class.text-right]="esNumero(c.tipo)">{{ t.totales[i] === null && !esNumero(c.tipo) ? '' : textoCelda(t.totales[i], c.tipo) }}</td> }
                      </tr></tfoot>
                    }
                  </table>
                </div>
                @if (t.filas.length > filasVisibles().length) {
                  <p class="mt-2 text-sm text-on-surface-variant">Se muestran {{ filasVisibles().length }} de {{ t.filas.length }} filas. El Excel las incluye todas.</p>
                }

                <form (ngSubmit)="guardar(false)" class="mt-8 pt-6 border-t border-outline-variant">
                  <h2 class="text-lg font-semibold mb-3">{{ abierto() ? 'Guardar los cambios' : 'Guardar para usarlo otra vez' }}</h2>
                  <div class="flex items-end gap-4 flex-wrap">
                    <label class="block text-sm font-semibold flex-1 min-w-[14rem]">Nombre
                      <input name="nombre" maxlength="100" class="campo mt-1 font-normal" [ngModel]="nombreNuevo()" (ngModelChange)="nombreNuevo.set($event)" placeholder="Ej: Informe anual para el financiador" /></label>
                    <label class="flex items-center gap-2 py-2.5"><input name="compartido" type="checkbox" class="w-4 h-4 accent-primary" [ngModel]="compartido()" (ngModelChange)="compartido.set($event)" /> Compartir con el equipo</label>
                    @if (abierto()?.puedeModificarse) {
                      <button type="button" (click)="guardar(true)" [disabled]="guardando()" class="px-4 py-2.5 rounded-lg border border-outline-variant font-semibold text-primary hover:bg-primary-fixed disabled:opacity-50">Guardar como copia</button>
                    }
                    <button type="submit" [disabled]="guardando()" class="px-5 py-2.5 rounded-lg bg-primary text-white font-semibold hover:bg-primary-dark transition-colors disabled:opacity-50">{{ abierto() && !abierto()!.puedeModificarse ? 'Guardar mi copia' : 'Guardar' }}</button>
                  </div>
                  <p class="mt-2 text-sm text-on-surface-variant">Se guarda la configuración, no los datos. Al compartirlo, cada persona ve solo los programas que tiene permitidos.</p>
                </form>
              }
            }
          }
        </div>
        @if (paso() !== 'resultado') {
          <div class="flex justify-end px-6 py-4 border-t border-outline-variant">
            <button type="button" (click)="ir(paso() === 'filtros' ? 'contenido' : 'resultado')" class="px-5 py-2.5 rounded-lg font-semibold bg-primary text-white hover:bg-primary-dark transition-colors">{{ paso() === 'filtros' ? 'Elegir qué mostrar' : 'Ver el resultado' }}</button>
          </div>
        }
      </div>
    }
  </div>
  `,
  styles: [ESTILOS_CAMPO],
})
export class ReportesComponent implements OnInit {
  readonly MODELOS = MODELOS;
  readonly PASOS: { id: Paso; titulo: string }[] = [{ id: 'filtros', titulo: 'A quiénes' }, { id: 'contenido', titulo: 'Qué mostrar' }, { id: 'resultado', titulo: 'Resultado' }];
  readonly TIPOS: TipoPrograma[] = ['DIPLOMADO', 'CURSO', 'TALLER'];
  readonly RESULTADOS: EstadoAprovechamiento[] = ['PENDIENTE', 'APROBADO', 'REPROBADO', 'ABANDONO'];
  readonly GENEROS: Genero[] = ['FEMENINO', 'MASCULINO', 'OTRO', 'PREFIERO_NO_INDICAR'];
  readonly NIVELES: NivelEducativo[] = ['SECUNDARIA', 'TECNICO_MEDIO', 'TECNICO_SUPERIOR', 'LICENCIATURA', 'ESPECIALIZACION', 'MAESTRIA', 'DOCTORADO'];
  readonly textoCelda = textoCelda;

  opciones = signal<OpcionesReporte | null>(null);
  errorOpciones = signal(false);
  guardados = signal<ReporteGuardado[]>([]);
  errorGuardados = signal(false);
  programas = signal<ProgramaResponse[]>([]);
  paises = signal<PaisResponse[]>([]);
  ciudades = signal<CiudadResponse[]>([]);

  armando = signal(false);
  paso = signal<Paso>('filtros');
  nombre = signal('');
  config = signal<ConfiguracionReporte>({ filtro: {}, columnas: [], agrupaciones: [], indicadores: [] });
  esResumen = signal(true);
  filtro = computed(() => this.config().filtro);

  tabla = signal<TablaReporte | null>(null);
  generando = signal(false);
  exportando = signal(false);
  error = signal('');
  private pedido?: Subscription;
  private pedidoCiudades?: Subscription;

  /** El reporte guardado del que se partió; null si es nuevo. */
  abierto = signal<ReporteGuardado | null>(null);
  nombreNuevo = signal('');
  compartido = signal(false);
  guardando = signal(false);

  filasVisibles = computed(() => this.tabla()?.filas.slice(0, MAXIMO_EN_PANTALLA) ?? []);
  datosPersonales = computed(() => {
    const claves = this.tabla()?.columnas.map(c => c.clave) ?? [];
    return (this.opciones()?.columnas ?? []).filter(c => c.personal && claves.includes(c.clave)).map(c => c.titulo);
  });
  programasFiltrados = computed(() => this.programas().filter(p => programaFinalizo(p) && (!this.filtro().tipoPrograma || p.tipo === this.filtro().tipoPrograma)));

  /** Solo lo que corresponde a la forma elegida; lo otro se recuerda en pantalla por si se cambia de idea. */
  paraEnviar = computed<ConfiguracionReporte>(() => {
    const c = this.config();
    return this.esResumen() ? { ...c, columnas: [], agrupaciones: c.agrupaciones.filter(Boolean) } : { ...c, agrupaciones: [], indicadores: [] };
  });

  textoFiltros = computed(() => {
    const f = this.filtro();
    const legible = new LegiblePipe();
    const fecha = (v: string) => textoCelda(v, 'FECHA');
    const partes = [
      f.fechaDesde && f.fechaHasta ? `Finalizados del ${fecha(f.fechaDesde)} al ${fecha(f.fechaHasta)}` : f.fechaDesde ? `Finalizados desde el ${fecha(f.fechaDesde)}`
        : f.fechaHasta ? `Finalizados hasta el ${fecha(f.fechaHasta)}` : null,
      f.idPrograma ? this.nombrePrograma(this.programas().find(p => p.id === f.idPrograma)) : f.tipoPrograma ? legible.transform(f.tipoPrograma) : null,
      f.resultado && legible.transform(f.resultado), f.genero && legible.transform(f.genero), f.nivelEducativo && legible.transform(f.nivelEducativo),
      f.idCiudad ? this.ciudades().find(c => c.id === f.idCiudad)?.nombre ?? 'Una ciudad' : f.idPais ? this.paises().find(p => p.id === f.idPais)?.nombre ?? 'Un país' : null,
    ].filter(Boolean);
    return partes.length ? partes.join(' · ') : 'Todos los programas finalizados';
  });

  constructor(private reporteService: ReporteService, private programaService: ProgramaService, private ubicacionService: UbicacionService,
    private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  ngOnInit(): void {
    this.reporteService.opciones().subscribe({ next: o => this.opciones.set(o), error: () => this.errorOpciones.set(true) });
    this.programaService.listarTodos().subscribe(p => this.programas.set(p));
    this.ubicacionService.listarPaises().subscribe(p => this.paises.set(p));
    this.cargarGuardados();
  }

  usarModelo(m: { nombre: string; configuracion: Omit<ConfiguracionReporte, 'filtro'> }): void {
    this.empezar({ filtro: {}, ...m.configuracion }, m.nombre, null);
    this.ir('resultado');
  }

  desdeCero(): void {
    this.empezar({ filtro: {}, columnas: [], agrupaciones: [], indicadores: ['CANTIDAD'] }, '', null);
    this.esResumen.set(true);
    this.ir('filtros');
  }

  abrir(r: ReporteGuardado): void {
    this.empezar(r.configuracion, r.nombre, r);
    this.ir('resultado');
  }

  private empezar(c: ConfiguracionReporte, nombre: string, guardado: ReporteGuardado | null): void {
    this.esResumen.set(c.agrupaciones.length > 0);
    // Lo que no usa este reporte queda con valores razonables por si se cambia de resumen a lista.
    this.config.set({
      filtro: { ...c.filtro }, agrupaciones: [...c.agrupaciones],
      columnas: c.columnas.length ? [...c.columnas] : [...COLUMNAS_INICIALES], indicadores: c.indicadores.length ? [...c.indicadores] : ['CANTIDAD'],
    });
    this.nombre.set(nombre);
    this.abierto.set(guardado);
    this.nombreNuevo.set(guardado?.nombre ?? '');
    this.compartido.set(guardado?.puedeModificarse ? guardado.compartido : false);
    this.cargarCiudades(c.filtro.idPais ?? null);
    this.armando.set(true);
  }

  volver(): void {
    this.pedido?.unsubscribe();
    this.armando.set(false);
    this.cargarGuardados();
  }

  ir(paso: Paso): void {
    this.paso.set(paso);
    if (paso === 'resultado') this.generar();
  }

  filtrar(cambio: Partial<FiltroReporte>): void {
    this.config.update(c => ({ ...c, filtro: { ...c.filtro, ...cambio } }));
  }

  elegirPais(idPais: number | null): void {
    this.filtrar({ idPais, idCiudad: null });
    this.cargarCiudades(idPais);
  }

  agrupar(posicion: 0 | 1, clave: string | null): void {
    this.config.update(c => {
      const [primera, segunda] = posicion === 0 ? [clave, c.agrupaciones[1]] : [c.agrupaciones[0], clave];
      return { ...c, agrupaciones: primera ? [primera, ...(segunda && segunda !== primera ? [segunda] : [])] : [] };
    });
  }

  elegido(lista: Lista, clave: string): boolean {
    return this.config()[lista].includes(clave);
  }

  // En el orden del catálogo, no en el de los clics: así el reporte no cambia de forma al marcar y desmarcar.
  alternar(lista: Lista, clave: string): void {
    const catalogo: OpcionReporte[] = this.opciones()?.[lista] ?? [];
    this.config.update(c => {
      const elegidas = c[lista].includes(clave) ? c[lista].filter(x => x !== clave) : [...c[lista], clave];
      return { ...c, [lista]: catalogo.map(o => o.clave).filter(x => elegidas.includes(x)) };
    });
  }

  generar(): void {
    this.pedido?.unsubscribe();
    this.tabla.set(null);
    this.error.set(this.problema());
    if (this.error()) return;
    this.generando.set(true);
    this.pedido = this.reporteService.generar(this.paraEnviar()).subscribe({
      next: t => { this.generando.set(false); this.tabla.set(t); },
      error: err => { this.generando.set(false); this.error.set(err.mensaje || 'No se pudo generar el reporte.'); },
    });
  }

  private problema(): string {
    const c = this.paraEnviar();
    if (this.esResumen() && !c.agrupaciones.length) return 'Elige en «Qué mostrar» por cuál dato agrupar.';
    if (this.esResumen() && !c.indicadores.length) return 'Elige en «Qué mostrar» al menos un indicador.';
    if (!this.esResumen() && !c.columnas.length) return 'Elige en «Qué mostrar» al menos una columna.';
    if (c.filtro.fechaDesde && c.filtro.fechaHasta && c.filtro.fechaDesde > c.filtro.fechaHasta) return 'El periodo está al revés: revisa las fechas en «A quiénes».';
    return '';
  }

  async exportar(): Promise<void> {
    const tabla = this.tabla();
    if (!tabla) return;
    this.exportando.set(true);
    const titulo = this.nombre() || 'Reporte de beneficiarios';
    try {
      const archivo = titulo.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^\w]+/g, '-').toLowerCase();
      await descargarExcel(titulo, `${this.textoFiltros()} · ${tabla.total} beneficiarios · Generado el ${textoCelda(hoy(), 'FECHA')}`, tabla, `${archivo}-${hoy()}.xlsx`);
    } catch (e) {
      console.error('Exportar a Excel', e);
      this.toast.notificar('No se pudo generar el Excel', true);
    } finally {
      this.exportando.set(false);
    }
  }

  guardar(comoCopia: boolean): void {
    const nombre = this.nombreNuevo().trim();
    if (!nombre) { this.toast.notificar('Escribe un nombre para guardarlo', true); return; }
    const actual = this.abierto();
    const request = { nombre, compartido: this.compartido(), configuracion: this.paraEnviar() };
    this.guardando.set(true);
    const pedido = actual?.puedeModificarse && !comoCopia ? this.reporteService.actualizar(actual.id, request) : this.reporteService.guardar(request);
    pedido.subscribe({
      next: r => { this.guardando.set(false); this.abierto.set(r); this.nombre.set(r.nombre); this.toast.notificar('Reporte guardado', false); },
      error: err => { this.guardando.set(false); this.toast.notificar(err.mensaje || 'No se pudo guardar el reporte', true); },
    });
  }

  async eliminar(r: ReporteGuardado): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Eliminar reporte guardado',
      mensaje: `¿Eliminar «${r.nombre}»?${r.compartido ? ' Dejará de verlo todo el equipo.' : ''} Los datos de los beneficiarios no se tocan.`,
      textoConfirmar: 'Eliminar', peligroso: true,
    });
    if (!confirmado) return;
    this.reporteService.eliminar(r.id).subscribe({
      next: () => { this.guardados.update(l => l.filter(x => x.id !== r.id)); this.toast.notificar('Reporte eliminado', false); },
      error: err => this.toast.notificar(err.mensaje || 'No se pudo eliminar', true),
    });
  }

  /** En palabras: "Resumen por ciudad y resultado final" o "Lista con 8 columnas". */
  resumenDe(c: ConfiguracionReporte): string {
    if (!c.agrupaciones.length) return this.armando() && this.esResumen() ? 'Resumen' : `Lista con ${c.columnas.length} ${c.columnas.length === 1 ? 'columna' : 'columnas'}`;
    const titulo = (clave: string) => (this.opciones()?.agrupaciones.find(a => a.clave === clave)?.titulo ?? clave).toLowerCase();
    return 'Resumen por ' + c.agrupaciones.map(titulo).join(' y ');
  }

  esNumero(tipo: string): boolean {
    return tipo === 'ENTERO' || tipo === 'DECIMAL' || tipo === 'PORCENTAJE';
  }

  nombrePrograma(p: ProgramaResponse | undefined): string {
    return p ? p.nombre + (p.edicion ? ` (${p.edicion})` : '') : 'Un programa';
  }

  private cargarGuardados(): void {
    this.errorGuardados.set(false);
    this.reporteService.listarGuardados().subscribe({ next: r => this.guardados.set(r), error: () => this.errorGuardados.set(true) });
  }

  private cargarCiudades(idPais: number | null): void {
    this.pedidoCiudades?.unsubscribe();
    this.ciudades.set([]);
    if (idPais) this.pedidoCiudades = this.ubicacionService.listarCiudades(idPais).subscribe(c => this.ciudades.set(c));
  }
}
