import { Component, ElementRef, EventEmitter, Input, Output, ViewChild } from '@angular/core';

// Botón estilizado que envuelve un <input type="file"> oculto; no implementa ControlValueAccessor, se integra con (seleccionado).
@Component({
  selector: 'app-selector-archivo',
  standalone: true,
  template: `
  <div class="flex items-center gap-2 min-w-0">
    <button type="button" (click)="elegir()" [disabled]="disabled"
      class="px-3 py-2 rounded-lg border border-outline-variant bg-white hover:border-primary hover:bg-surface-low transition-colors text-xs font-bold text-on-surface flex items-center gap-1.5 shrink-0 disabled:opacity-50 disabled:cursor-not-allowed">
      <span class="material-symbols-outlined text-[16px] text-primary">upload_file</span>
      {{ nombreArchivo ? 'Cambiar archivo' : label }}
    </button>
    <input #entrada type="file" [attr.accept]="accept || null" [disabled]="disabled" (change)="onChange($event)" class="hidden" />
    @if (nombreArchivo) {
      <span class="text-xs text-on-surface-variant truncate flex items-center gap-1 min-w-0">
        <span class="material-symbols-outlined text-[14px] shrink-0">description</span>
        <span class="truncate">{{ nombreArchivo }}</span>
      </span>
    } @else {
      <span class="text-xs text-on-surface-variant">Ningún archivo seleccionado</span>
    }
  </div>
  `,
})
export class SelectorArchivoComponent {
  @Input() accept = '';
  @Input() label = 'Elegir archivo';
  @Input() disabled = false;
  @Input() nombreArchivo: string | null = null;
  @Output() seleccionado = new EventEmitter<File | null>();

  @ViewChild('entrada') private entrada!: ElementRef<HTMLInputElement>;

  elegir(): void {
    this.entrada.nativeElement.click();
  }

  onChange(event: Event): void {
    this.seleccionado.emit((event.target as HTMLInputElement).files?.[0] ?? null);
  }
}
