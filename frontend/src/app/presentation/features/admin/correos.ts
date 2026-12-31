import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Component, OnInit, signal } from '@angular/core';
import { CorreoService } from '../../../application/services/correo.service';
import { CorreoResponse, EstadoCorreo, ResumenCorreos, TipoCorreo } from '../../../domain/models/correo.model';
import { PageResponse } from '../../../domain/models/usuario.model';
import { ConfirmDialogService } from '../../shared/services/confirm-dialog.service';
import { ToastService } from '../../shared/services/toast.service';

const ESTADOS: Record<EstadoCorreo, { label: string; badge: string }> = {
  FALLIDO: { label: 'Fallido', badge: 'bg-error-container text-on-error-container' },
  PENDIENTE: { label: 'Pendiente', badge: 'bg-amber-100 text-amber-800' },
  ENVIANDO: { label: 'Enviando', badge: 'bg-blue-100 text-blue-800' },
  ENVIADO: { label: 'Enviado', badge: 'bg-secondary-light text-on-secondary-container' },
  REEMPLAZADO: { label: 'Reemplazado', badge: 'bg-surface-high text-on-surface-variant' },
  SIMULADO: { label: 'Simulado', badge: 'bg-surface-high text-on-surface-variant' },
};
const TIPOS: Record<TipoCorreo, string> = {
  VERIFICACION_CUENTA: 'Verificación de cuenta', RECUPERACION_CONTRASENA: 'Recuperación de contraseña', CUENTA_CREADA: 'Cuenta creada',
  RECHAZO_IDENTIDAD: 'Rechazo de identidad', CORRECCION_CARNET: 'Corrección del carnet', RESULTADO_POSTULACION: 'Resultado de postulación', RECORDATORIO: 'Recordatorio',
  DOCUMENTO_OBSERVADO: 'Documento observado',
};

/** Correos enviados, por enviar y fallidos. No muestra su contenido. */
@Component({
  selector: 'app-correos',
  imports: [RouterLink, DatePipe],
  template: `
  <div>
    <div class="mb-6 flex items-start justify-between gap-3 flex-wrap">
      <div>
        <a routerLink="/admin/configuracion" class="text-primary font-semibold hover:underline">Configuración</a>
        <h1 class="text-3xl font-extrabold text-tinta">Correos</h1>
        <p class="text-on-surface-variant">Si un envío falla, el sistema lo reintenta solo durante casi un día.</p>
      </div>
      <button type="button" (click)="cargar()" class="px-4 py-2.5 rounded-xl font-semibold text-primary border border-primary hover:bg-primary-fixed transition-colors flex items-center gap-2">
        <span class="material-symbols-outlined text-[18px]">refresh</span> Actualizar
      </button>
    </div>

    <div class="flex flex-wrap gap-2 mb-4" role="group" aria-label="Filtrar por estado">
      <button type="button" (click)="filtrar(undefined)" [attr.aria-pressed]="!estado()" class="px-3 py-1.5 rounded-lg text-sm font-semibold border transition-colors"
        [class]="!estado() ? 'bg-primary text-white border-primary' : 'border-outline-variant hover:bg-surface-low'">Todos</button>
      @for (e of estados; track e) {
        <button type="button" (click)="filtrar(e)" [attr.aria-pressed]="estado() === e" class="px-3 py-1.5 rounded-lg text-sm font-semibold border transition-colors"
          [class]="estado() === e ? 'bg-primary text-white border-primary' : 'border-outline-variant hover:bg-surface-low'">
          {{ ESTADOS[e].label }} ({{ resumen()?.[e] ?? 0 }})
        </button>
      }
    </div>
    @if (estado() === 'SIMULADO') {
      <p class="mb-4 text-sm text-on-surface-variant">Simulado: el envío real estaba desactivado, así que el correo solo se escribió en el registro del servidor.</p>
    }

    <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden">
      @if (error()) {
        <p class="p-6 text-error">No se pudieron cargar los correos.</p>
      } @else if (!pagina()) {
        <p class="p-6 text-on-surface-variant">Cargando...</p>
      } @else {
        <ul class="divide-y divide-outline-variant">
          @for (c of pagina()!.contenido; track c.id) {
            <li class="px-6 py-4 flex items-start justify-between gap-4 flex-wrap">
              <div class="min-w-0 flex-1">
                <p class="font-semibold text-sm break-words">{{ TIPOS[c.tipo] }} · {{ c.destinatario }}</p>
                <p class="text-xs text-on-surface-variant mt-0.5">
                  Creado {{ c.creado | date:'dd/MM/yyyy HH:mm' }}
                  @if (c.enviado) { · Enviado {{ c.enviado | date:'dd/MM/yyyy HH:mm' }} }
                  @if (c.intentos > 0) { · {{ c.intentos }} {{ c.intentos === 1 ? 'intento' : 'intentos' }} }
                  @if (c.estado === 'PENDIENTE' && c.proximoIntento) { · Próximo intento {{ c.proximoIntento | date:'dd/MM/yyyy HH:mm' }} }
                </p>
                @if (c.error) { <p class="text-xs text-error mt-1 break-words">{{ c.error }}</p> }
              </div>
              <div class="flex items-center gap-3">
                <span class="px-3 py-1 etiqueta" [class]="ESTADOS[c.estado].badge">{{ ESTADOS[c.estado].label }}</span>
                @if (c.puedeReintentarse) {
                  <button type="button" (click)="reintentar(c)" [disabled]="reintentando() !== null" class="text-xs font-semibold text-primary hover:underline disabled:opacity-50">Reintentar</button>
                }
              </div>
            </li>
          } @empty {
            <li class="px-6 py-10 text-center text-on-surface-variant">No hay correos{{ estado() ? ' en este estado' : '' }}.</li>
          }
        </ul>
        @if (pagina()!.totalPaginas > 1) {
          <div class="flex items-center justify-between px-6 py-3 border-t border-outline-variant text-sm">
            <button type="button" (click)="ir(-1)" [disabled]="numero() === 0" class="font-semibold text-primary disabled:opacity-40">Anterior</button>
            <span>Página {{ numero() + 1 }} de {{ pagina()!.totalPaginas }}</span>
            <button type="button" (click)="ir(1)" [disabled]="numero() + 1 >= pagina()!.totalPaginas" class="font-semibold text-primary disabled:opacity-40">Siguiente</button>
          </div>
        }
      }
    </div>
  </div>
  `,
})
export class CorreosComponent implements OnInit {
  ESTADOS = ESTADOS;
  TIPOS = TIPOS;
  estados = Object.keys(ESTADOS) as EstadoCorreo[];

  estado = signal<EstadoCorreo | undefined>(undefined);
  numero = signal(0);
  pagina = signal<PageResponse<CorreoResponse> | null>(null);
  resumen = signal<ResumenCorreos | null>(null);
  error = signal(false);
  reintentando = signal<number | null>(null);

  constructor(private correoService: CorreoService, private confirmDialog: ConfirmDialogService, private toast: ToastService) {}

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.error.set(false);
    const estado = this.estado();
    const numero = this.numero();
    this.correoService.listar(numero, 20, estado).subscribe({
      // Si mientras tanto se cambió el filtro o la página, esta respuesta ya no corresponde.
      next: (p) => { if (estado === this.estado() && numero === this.numero()) this.pagina.set(p); },
      error: () => this.error.set(true),
    });
    this.correoService.resumen().subscribe({ next: (r) => this.resumen.set(r), error: () => {} });
  }

  filtrar(estado: EstadoCorreo | undefined): void {
    this.estado.set(estado);
    this.numero.set(0);
    this.cargar();
  }

  ir(paso: 1 | -1): void {
    this.numero.update(n => n + paso);
    this.cargar();
  }

  async reintentar(c: CorreoResponse): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Reintentar correo',
      mensaje: `Se volverá a enviar a ${c.destinatario} en menos de un minuto.${c.error ? '\n\nMotivo del fallo: ' + c.error : ''}`,
      textoConfirmar: 'Reintentar',
    });
    if (!confirmado) return;
    this.reintentando.set(c.id);
    this.correoService.reintentar(c.id).subscribe({
      next: () => { this.reintentando.set(null); this.toast.notificar('El correo volvió a la lista de envío', false); this.cargar(); },
      error: (err) => { this.reintentando.set(null); this.toast.notificar(err.mensaje || 'No se pudo reintentar', true); },
    });
  }
}
