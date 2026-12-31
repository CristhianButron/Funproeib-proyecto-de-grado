import { Component, OnDestroy, OnInit, Signal, signal } from '@angular/core';
import { DatePipe, Location } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { UsuarioService } from '../../../application/services/usuario.service';
import { ConfirmDialogService } from '../../shared/services/confirm-dialog.service';
import { ToastService } from '../../shared/services/toast.service';
import { LecturaCarnet, MedicionRevision, ResultadoCampo, UsuarioResponse } from '../../../domain/models/usuario.model';

const RESULTADOS: Record<ResultadoCampo, { texto: string; icono: string; clase: string }> = {
  COINCIDE: { texto: 'Coincide', icono: 'check_circle', clase: 'bg-secondary-light text-on-secondary-container' },
  NO_COINCIDE: { texto: 'No coincide', icono: 'error', clase: 'bg-error-container text-on-error-container' },
  REVISAR_COMPLEMENTO: { texto: 'Revisar complemento', icono: 'help', clase: 'bg-surface-high text-on-surface-variant' },
  NO_LEGIBLE: { texto: 'No legible', icono: 'visibility_off', clase: 'bg-surface-high text-on-surface-variant' },
};
const ESPERA_LECTURA_MS = 4000;

// Verificación de identidad de una cuenta: página propia (/admin/usuarios/:id), no un modal flotante.
@Component({
  selector: 'app-ficha-usuario',
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
  <div class="max-w-3xl mx-auto">
    <div class="mb-4 flex items-center justify-between flex-wrap gap-2">
      <nav class="flex items-center gap-1.5 text-sm min-w-0" aria-label="Ruta de navegación">
        <a routerLink="../../usuarios" class="font-semibold text-on-surface-variant hover:text-primary transition-colors">Usuarios</a>
        <span class="material-symbols-outlined text-[16px] text-on-surface-variant">chevron_right</span>
        <span class="font-semibold text-on-surface truncate">{{ usuario()?.nombreCompleto || 'Ficha' }}</span>
      </nav>
      <button (click)="volver()" class="text-sm font-semibold text-on-surface-variant hover:text-primary flex items-center gap-1 shrink-0">
        <span class="material-symbols-outlined text-[18px]">arrow_back</span> Volver
      </button>
    </div>

    @if (cargando()) {
      <p class="text-on-surface-variant py-10 text-center">Cargando...</p>
    } @else if (!usuario()) {
      <div class="bg-white rounded-xl border border-outline-variant p-10 text-center text-on-surface-variant">
        No se encontró la cuenta.
      </div>
    } @else {
      <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden">
        <div class="bg-primary text-white px-6 py-5 flex items-center justify-between flex-wrap gap-3">
          <h1 class="font-bold text-xl flex items-center gap-2"><span class="material-symbols-outlined">fingerprint</span> Verificación de identidad</h1>
          @if (usuario()!.identidadVerificada) {
            <span class="px-3 py-1 rounded-full text-xs font-bold bg-white/20 flex items-center gap-1">
              <span class="material-symbols-outlined text-[16px]">verified</span> {{ usuario()!.verificadaAutomaticamente ? 'Verificada automáticamente' : 'Verificada' }}
            </span>
          }
        </div>

        <div class="p-6 space-y-5">
          <div>
            <p class="font-semibold text-lg">{{ usuario()!.nombreCompleto }}</p>
            <p class="text-sm text-on-surface-variant">CI: {{ usuario()!.ci }}{{ usuario()!.ciExtension ? ' ' + usuario()!.ciExtension : '' }} · {{ usuario()!.correo }}</p>
          </div>
          @if (usuario()!.verificadaAutomaticamente) {
            <p class="p-4 rounded-lg bg-primary-fixed text-primary text-sm">
              <b>Esta cuenta se habilitó sola</b> porque el CI, los nombres y los apellidos coinciden con un carnet vigente. La lectura no puede saber si el carnet es auténtico: si dudas, pide una corrección y la cuenta volverá a quedar en revisión.
            </p>
          }
          <p class="text-xs text-on-surface-variant">Compara las fotos con el nombre y CI declarados antes de decidir.</p>
          <div class="grid sm:grid-cols-2 gap-4">
            <div>
              <p class="text-xs font-bold text-on-surface-variant mb-2">Anverso</p>
              @if (imgAnverso()) {
                <img [src]="imgAnverso()" class="w-full rounded-lg border border-outline-variant" alt="Anverso del carnet" />
              } @else {
                <p class="text-sm text-on-surface-variant">Cargando...</p>
              }
            </div>
            <div>
              <p class="text-xs font-bold text-on-surface-variant mb-2">Reverso</p>
              @if (imgReverso()) {
                <img [src]="imgReverso()" class="w-full rounded-lg border border-outline-variant" alt="Reverso del carnet" />
              } @else {
                <p class="text-sm text-on-surface-variant">Cargando...</p>
              }
            </div>
          </div>
          @if (lectura(); as l) {
            @if (l.habilitado || l.estado === 'LISTA') {
              <section class="rounded-lg border border-outline-variant p-4 space-y-3" aria-label="Lectura automática del carnet">
                <div class="flex items-center justify-between flex-wrap gap-2">
                  <h2 class="font-bold text-sm flex items-center gap-1">
                    <span class="material-symbols-outlined text-[18px]">document_scanner</span> Lectura automática
                  </h2>
                  @if (l.habilitado && l.estado !== 'PENDIENTE') {
                    <button (click)="leerCarnet()" class="text-sm font-semibold text-primary hover:underline">{{ l.estado ? 'Volver a leer' : 'Leer carnet' }}</button>
                  }
                </div>
                <div aria-live="polite">
                  @switch (l.estado) {
                    @case ('LISTA') {
                      @for (aviso of avisos(l); track aviso) {
                        <p class="mb-2 p-3 rounded-lg bg-amber-100 text-amber-800 text-sm flex items-start gap-2">
                          <span class="material-symbols-outlined text-[18px]">warning</span> <span>{{ aviso }}</span>
                        </p>
                      }
                      <ul class="divide-y divide-outline-variant">
                        @for (fila of filas(l); track fila.nombre) {
                          <li class="py-2 flex items-start justify-between gap-3">
                            <div class="min-w-0 text-sm">
                              <p class="font-semibold">{{ fila.nombre }}</p>
                              <p class="text-on-surface-variant break-words">Registro: {{ fila.campo.declarado }}</p>
                              <p class="text-on-surface-variant break-words">Carnet: {{ fila.campo.leido || '—' }}</p>
                            </div>
                            <span class="shrink-0 px-2.5 py-1 rounded-full text-xs font-bold flex items-center gap-1 {{ fila.resultado.clase }}">
                              <span class="material-symbols-outlined text-[16px]">{{ fila.resultado.icono }}</span> {{ fila.resultado.texto }}
                            </span>
                          </li>
                        }
                        <li class="py-2 text-sm">
                          <p class="font-semibold">Vencimiento</p>
                          <p class="text-on-surface-variant">Carnet: {{ l.vencimiento ? (l.vencimiento | date:'dd/MM/yyyy') : 'no se pudo leer' }}</p>
                        </li>
                      </ul>
                    }
                    @case ('PENDIENTE') { <p class="text-sm text-on-surface-variant">Leyendo el carnet… Puedes revisar las fotos mientras tanto.</p> }
                    @case ('FALLIDA') { <p class="text-sm text-on-surface-variant">No se pudo leer el carnet. Revísalo a mano con las fotos.</p> }
                    @default { <p class="text-sm text-on-surface-variant">Este carnet todavía no se leyó.</p> }
                  }
                </div>
                <p class="text-xs text-on-surface-variant">Solo es una ayuda: puede equivocarse y no demuestra que el carnet sea auténtico. Si algo no coincide, decides tú.</p>
              </section>
            }
          }
          @if (usuario()!.motivoCorreccion; as motivoPedido) {
            <div class="p-4 rounded-lg bg-primary-fixed text-primary text-sm">
              <p class="font-bold flex items-center gap-1"><span class="material-symbols-outlined text-[18px]">schedule_send</span> Se espera que la persona corrija las fotos</p>
              <p class="mt-1 whitespace-pre-line break-words">{{ motivoPedido }}</p>
              <p class="mt-1 text-xs">Su enlace vence el {{ usuario()!.correccionVence | date:'dd/MM/yyyy HH:mm' }}. Si se le pasa, vuelve a pedir la corrección.</p>
            </div>
          }
          @if (pidiendo()) {
            <div class="rounded-lg border border-outline-variant p-4">
              <label for="motivo-correccion" class="text-sm font-semibold">¿Qué debe corregir la persona?</label>
              <textarea id="motivo-correccion" [(ngModel)]="motivo" maxlength="500" rows="3"
                class="w-full mt-1 px-3 py-2 rounded-lg border border-outline-variant text-sm outline-none focus:border-primary"></textarea>
              <p class="text-xs text-on-surface-variant">Se le enviará por correo con un enlace para subir las fotos de nuevo. Su cuenta y sus datos se conservan. Si el error está en el nombre o el CI, corrígelo tú desde Usuarios.</p>
              <div class="flex justify-end gap-2 mt-2">
                <button type="button" (click)="pidiendo.set(false)" class="px-3 py-1.5 rounded-lg text-sm font-semibold text-on-surface-variant hover:bg-surface-high">Cancelar</button>
                <button type="button" (click)="pedirCorreccion()" [disabled]="enviando() || !motivo.trim()"
                  class="px-3 py-1.5 rounded-lg text-sm font-bold bg-primary text-white disabled:opacity-50">{{ enviando() ? 'Enviando...' : 'Enviar pedido' }}</button>
              </div>
            </div>
          }
          @if (!usuario()!.identidadVerificada || usuario()!.verificadaAutomaticamente) {
            <div class="flex flex-wrap gap-2 pt-4 border-t border-outline-variant">
              <button (click)="verificarIdentidad()" class="px-4 py-2 rounded-lg text-sm font-bold bg-primary text-white hover:bg-primary-dark transition-colors flex items-center gap-1">
                <span class="material-symbols-outlined text-[18px]">check_circle</span> {{ usuario()!.verificadaAutomaticamente ? 'Confirmar verificación' : 'Verificar identidad' }}
              </button>
              <button (click)="abrirCorreccion()" class="px-4 py-2 rounded-lg text-sm font-bold border border-primary text-primary hover:bg-primary-fixed transition-colors flex items-center gap-1">
                <span class="material-symbols-outlined text-[18px]">edit_document</span> {{ usuario()!.motivoCorreccion ? 'Volver a pedir corrección' : 'Pedir corrección' }}
              </button>
              <button (click)="rechazarIdentidad()" class="px-4 py-2 rounded-lg text-sm font-bold bg-error text-white hover:opacity-90 transition-colors flex items-center gap-1">
                <span class="material-symbols-outlined text-[18px]">block</span> Rechazar y eliminar cuenta
              </button>
            </div>
            <p class="text-xs text-on-surface-variant">Si la foto no se ve bien o el carnet está vencido, pide una corrección. Rechaza solo si sospechas de una falsificación.</p>
          }
        </div>
      </div>
    }
  </div>
  `,
})
export class FichaUsuarioComponent implements OnInit, OnDestroy {
  cargando = signal(true);
  usuario = signal<UsuarioResponse | null>(null);
  imgAnverso = signal<string | null>(null);
  imgReverso = signal<string | null>(null);
  lectura = signal<LecturaCarnet | null>(null);
  pidiendo = signal(false);
  enviando = signal(false);
  motivo = '';
  private inicioRevision = 0;
  private espera?: ReturnType<typeof setTimeout>;
  private destruido = false;

  readonly mensaje: Signal<string | null>;
  readonly mensajeError: Signal<boolean>;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private location: Location,
    private usuarioService: UsuarioService,
    private confirmDialog: ConfirmDialogService,
    private toast: ToastService,
  ) {
    this.mensaje = toast.mensaje;
    this.mensajeError = toast.esError;
  }

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) { this.cargando.set(false); return; }
    this.cargar(id);
  }

  ngOnDestroy(): void {
    this.destruido = true;
    clearTimeout(this.espera);
  }

  filas(l: LecturaCarnet) {
    return [{ nombre: 'Número de CI', campo: l.ci! }, { nombre: 'Nombres', campo: l.nombres! }, { nombre: 'Apellidos', campo: l.apellidos! }]
      .map(f => ({ ...f, resultado: RESULTADOS[f.campo.resultado] }));
  }

  avisos(l: LecturaCarnet): string[] {
    return [
      ...(l.vencido ? ['El carnet está vencido, según la fecha leída. Confírmalo en la foto.'] : []),
      ...(l.ciReverso ? [`El anverso y el reverso podrían ser de carnets distintos: el anverso dice ${l.ci?.leido} y el reverso, ${l.ciReverso}. Confírmalo en las fotos.`] : []),
    ];
  }

  // Propone el motivo según los avisos; quien revisa lo puede cambiar.
  abrirCorreccion(): void {
    const l = this.lectura();
    this.motivo = [
      ...(l?.vencido ? ['Tu carnet está vencido: sube las fotos del vigente.'] : []),
      ...(l?.ciReverso ? ['El anverso y el reverso no parecen ser del mismo carnet: sube los dos lados del mismo documento.'] : []),
    ].join('\n');
    this.pidiendo.set(true);
  }

  pedirCorreccion(): void {
    const u = this.usuario();
    if (!u || !this.motivo.trim() || this.enviando()) return;
    this.enviando.set(true);
    this.usuarioService.pedirCorreccionCarnet(u.id, this.motivo.trim(), this.medicion()).subscribe({
      next: (actualizado) => {
        this.enviando.set(false);
        this.pidiendo.set(false);
        this.usuario.set(actualizado);
        this.notificar(`Se pidió la corrección a ${actualizado.nombreCompleto}.`, false);
      },
      error: (err) => { this.enviando.set(false); this.notificar(err.mensaje || 'No se pudo pedir la corrección', true); },
    });
  }

  leerCarnet(): void {
    const u = this.usuario();
    if (!u) return;
    this.usuarioService.volverALeerCarnet(u.id).subscribe({
      next: (l) => this.mostrarLectura(u.id, l),
      error: (err) => this.notificar(err.mensaje || 'No se pudo pedir la lectura del carnet', true),
    });
  }

  // Sin lectura la revisión sigue igual que siempre: un error aquí no se muestra.
  private cargarLectura(id: number): void {
    this.usuarioService.obtenerLecturaCarnet(id).subscribe({ next: (l) => this.mostrarLectura(id, l), error: () => {} });
  }

  private mostrarLectura(id: number, l: LecturaCarnet): void {
    if (this.destruido) return;
    // Al terminar la lectura la cuenta pudo quedar habilitada sola.
    if (this.lectura()?.estado === 'PENDIENTE' && l.estado === 'LISTA') {
      this.usuarioService.obtenerPorId(id).subscribe({ next: (u) => this.usuario.set(u), error: () => {} });
    }
    this.lectura.set(l);
    clearTimeout(this.espera);
    if (l.habilitado && l.estado === 'PENDIENTE') {
      this.espera = setTimeout(() => this.cargarLectura(id), ESPERA_LECTURA_MS);
    }
  }

  private medicion(): MedicionRevision {
    return { segundos: Math.round((Date.now() - this.inicioRevision) / 1000), conOcr: this.lectura()?.estado === 'LISTA' };
  }

  private cargar(id: number): void {
    this.cargando.set(true);
    this.usuarioService.obtenerPorId(id).subscribe({
      next: (u) => {
        this.usuario.set(u);
        this.cargando.set(false);
        this.inicioRevision = Date.now();
        this.cargarLectura(id);
        this.usuarioService.obtenerCarnet(id, 'anverso').subscribe(blob => this.imgAnverso.set(URL.createObjectURL(blob)));
        this.usuarioService.obtenerCarnet(id, 'reverso').subscribe(blob => this.imgReverso.set(URL.createObjectURL(blob)));
      },
      error: () => this.cargando.set(false),
    });
  }

  verificarIdentidad(): void {
    const u = this.usuario();
    if (!u) return;
    this.usuarioService.verificarIdentidad(u.id, this.medicion()).subscribe({
      next: (actualizado) => { this.usuario.set(actualizado); this.pidiendo.set(false); this.notificar(`Identidad de ${actualizado.nombreCompleto} verificada.`, false); },
      error: (err) => this.notificar(err.mensaje || 'No se pudo verificar la identidad', true),
    });
  }

  // Elimina la cuenta completa: pide confirmación fuerte y vuelve al listado, el registro deja de existir.
  async rechazarIdentidad(): Promise<void> {
    const u = this.usuario();
    if (!u) return;
    // Se mide hasta aquí: leer el aviso de confirmación no es parte de la revisión.
    const medicion = this.medicion();
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Rechazar identidad',
      mensaje: `¿Rechazar la identidad de ${u.nombreCompleto}?\n\n` +
        'Esta acción ELIMINA PERMANENTEMENTE su cuenta y todas sus postulaciones, ' +
        'y le envía un correo informando que se detectó un posible intento de falsificación de identidad. No se puede deshacer.',
      textoConfirmar: 'Rechazar y eliminar cuenta',
      peligroso: true,
    });
    if (!confirmado) return;

    this.usuarioService.rechazarIdentidad(u.id, medicion).subscribe({
      next: () => this.router.navigate(['..'], { relativeTo: this.route }),
      error: (err) => this.notificar(err.mensaje || 'No se pudo rechazar la identidad', true),
    });
  }

  volver(): void {
    this.location.back();
  }

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
