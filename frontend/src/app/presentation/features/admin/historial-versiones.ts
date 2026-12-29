import { DatePipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { DocumentoVersion } from '../../../domain/models/documento.model';
import { badgeDocumento, labelDocumento } from '../../shared/utils/estado-colores';

/** Cada versión entregada de un documento, con su autor y el resultado de su revisión. */
@Component({
  selector: 'app-historial-versiones',
  imports: [DatePipe],
  template: `
    <ol class="space-y-2">
      @for (v of versiones(); track v.numero) {
        <li class="bg-white rounded-lg px-3 py-2 text-xs">
          <div class="flex items-center justify-between gap-2 flex-wrap">
            <p><b>Versión {{ v.numero }}</b> · {{ v.fechaCarga | date:'dd/MM/yyyy HH:mm' }} · {{ v.nombreAutor || 'autor no registrado' }}</p>
            <div class="flex items-center gap-2">
              <button type="button" (click)="ver.emit(v)" [attr.aria-label]="'Ver versión ' + v.numero" class="font-semibold text-primary hover:underline">Ver</button>
              @if (v.tipo !== 'ENLACE') {
                <button type="button" (click)="descargar.emit(v)" [attr.aria-label]="'Descargar versión ' + v.numero" class="font-semibold text-primary hover:underline">Descargar</button>
              }
              <span class="px-2 py-0.5 rounded-full font-bold" [class]="badge(v.estado)">{{ label(v.estado) }}</span>
            </div>
          </div>
          @if (v.fechaRevision) {
            <p class="text-on-surface-variant mt-1">Revisado el {{ v.fechaRevision | date:'dd/MM/yyyy HH:mm' }}{{ v.nombreRevisor ? ' por ' + v.nombreRevisor : '' }}</p>
          }
          @if (v.motivo) { <p class="mt-1 break-words whitespace-pre-line">{{ v.motivo }}</p> }
        </li>
      }
    </ol>
  `,
})
export class HistorialVersionesComponent {
  versiones = input.required<DocumentoVersion[]>();
  ver = output<DocumentoVersion>();
  descargar = output<DocumentoVersion>();

  badge = badgeDocumento;
  label = labelDocumento;
}
