import { DatePipe } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { UsuarioService } from '../../../application/services/usuario.service';
import { CorreccionPendiente } from '../../../domain/models/usuario.model';
import { FotoCarnetComponent } from '../../shared/components/foto-carnet.component';

/** Se abre desde el correo que pide corregir las fotos del carnet: no necesita sesión. */
@Component({
  selector: 'app-corregir-carnet',
  imports: [DatePipe, RouterLink, FotoCarnetComponent],
  template: `
  <div class="min-h-screen flex items-center justify-center bg-surface p-6">
    <div class="w-full max-w-xl bg-white rounded-2xl border border-outline-variant shadow-card p-8">
      <img src="logo-funproeib.png" alt="Funproeib" class="h-16 w-auto mx-auto mb-6" />

      @switch (estado()) {
        @case ('cargando') { <p class="text-center text-on-surface-variant">Cargando...</p> }
        @case ('noValido') {
          <div class="text-center">
            <span class="material-symbols-outlined text-5xl text-error">error</span>
            <h1 class="text-xl font-extrabold text-primary-dark mt-4">No se puede usar este enlace</h1>
            <p class="mt-2 text-on-surface-variant">{{ error() }}</p>
          </div>
        }
        @case ('exito') {
          <div class="text-center">
            <span class="material-symbols-outlined text-5xl text-secondary">check_circle</span>
            <h1 class="text-xl font-extrabold text-primary-dark mt-4">¡Fotos recibidas!</h1>
            <p class="mt-2 text-on-surface-variant">Las compararemos con tus datos. Si algo no coincide, las revisará un administrador. Podrás iniciar sesión cuando tu identidad quede verificada.</p>
            <a routerLink="/" class="inline-block mt-6 px-6 py-3 rounded-lg font-bold bg-primary text-white hover:bg-primary-dark transition-colors">Volver al inicio</a>
          </div>
        }
        @case ('formulario') {
          <h1 class="text-xl font-extrabold text-primary-dark text-center">Corrige las fotos de tu carnet</h1>
          <p class="text-on-surface-variant text-sm text-center mt-2 mb-5">Tu cuenta sigue registrada. Solo tienes que subir de nuevo los dos lados.</p>

          <div class="mb-5 p-3 rounded-lg bg-surface-low text-sm">
            <p class="font-semibold">Qué debes corregir</p>
            <p class="mt-1 whitespace-pre-line break-words">{{ correccion()!.motivo }}</p>
            <p class="mt-2 text-xs text-on-surface-variant">Puedes hacerlo hasta el {{ correccion()!.vence | date:'dd/MM/yyyy HH:mm' }}.</p>
          </div>

          @if (error()) {
            <div class="mb-5 p-3 rounded-lg bg-error-container text-on-error-container text-sm flex items-center gap-2" role="alert">
              <span class="material-symbols-outlined text-[20px]">error</span> {{ error() }}
            </div>
          }

          <div class="space-y-4">
            <app-foto-carnet lado="anverso" (cambio)="carnetAnverso.set($event)" />
            <app-foto-carnet lado="reverso" (cambio)="carnetReverso.set($event)" />
            <button type="button" (click)="enviar()" [disabled]="!carnetAnverso() || !carnetReverso() || enviando()"
              class="w-full py-3 rounded-lg font-bold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50 flex items-center justify-center gap-2">
              <span class="material-symbols-outlined">upload</span> {{ enviando() ? 'Enviando...' : 'Enviar fotos' }}
            </button>
          </div>
        }
      }
    </div>
  </div>
  `,
})
export class CorregirCarnetComponent implements OnInit {
  estado = signal<'cargando' | 'noValido' | 'formulario' | 'exito'>('cargando');
  correccion = signal<CorreccionPendiente | null>(null);
  carnetAnverso = signal<File | null>(null);
  carnetReverso = signal<File | null>(null);
  enviando = signal(false);
  error = signal<string | null>(null);
  private token = '';

  constructor(private route: ActivatedRoute, private usuarioService: UsuarioService) {}

  ngOnInit(): void {
    this.token = this.route.snapshot.queryParamMap.get('token') ?? '';
    if (!this.token) {
      this.rechazar('Este enlace no es válido.');
      return;
    }
    this.usuarioService.obtenerCorreccionCarnet(this.token).subscribe({
      next: (c) => { this.correccion.set(c); this.estado.set('formulario'); },
      error: (err) => this.rechazar(err.mensaje || 'No se pudo abrir el enlace. Vuelve a intentarlo más tarde.'),
    });
  }

  enviar(): void {
    const anverso = this.carnetAnverso(), reverso = this.carnetReverso();
    if (!anverso || !reverso || this.enviando()) return;
    this.enviando.set(true);
    this.error.set(null);
    this.usuarioService.corregirCarnet(this.token, anverso, reverso).subscribe({
      next: () => { this.enviando.set(false); this.estado.set('exito'); },
      error: (err) => { this.enviando.set(false); this.error.set(err.mensaje || 'No se pudieron enviar las fotos.'); },
    });
  }

  private rechazar(mensaje: string): void {
    this.error.set(mensaje);
    this.estado.set('noValido');
  }
}
