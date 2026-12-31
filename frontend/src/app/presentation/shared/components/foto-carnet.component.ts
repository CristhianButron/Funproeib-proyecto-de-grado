import { Component, input, output, signal } from '@angular/core';
import { revisarFoto } from '../utils/calidad-foto';

/** Elige la foto de un lado del carnet y avisa si parece borrosa o muy pequeña. El aviso no impide enviarla. */
@Component({
  selector: 'app-foto-carnet',
  host: { class: 'block' },
  template: `
    <label class="block text-sm font-semibold mb-1" [attr.for]="'carnet-' + lado()">Carnet de identidad - {{ lado() }} *</label>
    <input [id]="'carnet-' + lado()" type="file" accept="image/png,image/jpeg" (change)="elegir($event)"
      class="w-full px-3 py-2.5 rounded-lg border border-outline-variant outline-none focus:border-primary" />
    @if (archivo(); as a) { <p class="text-xs text-secondary mt-1 break-all">{{ a.name }}</p> }
    <div aria-live="polite">
      @if (aviso(); as texto) {
        <p class="mt-2 p-2 rounded-lg bg-amber-100 text-amber-800 text-xs flex items-start gap-1.5">
          <span class="material-symbols-outlined text-[16px]">warning</span> <span>{{ texto }} Si no puedes, continúa con esta.</span>
        </p>
      }
    </div>
  `,
})
export class FotoCarnetComponent {
  lado = input.required<'anverso' | 'reverso'>();
  cambio = output<File | null>();
  archivo = signal<File | null>(null);
  aviso = signal<string | null>(null);

  async elegir(evento: Event): Promise<void> {
    const archivo = (evento.target as HTMLInputElement).files?.[0] ?? null;
    this.archivo.set(archivo);
    this.aviso.set(null);
    this.cambio.emit(archivo);
    if (!archivo) return;
    const aviso = await revisarFoto(archivo);
    // Pudo elegir otra mientras se revisaba esta.
    if (this.archivo() === archivo) this.aviso.set(aviso);
  }
}
