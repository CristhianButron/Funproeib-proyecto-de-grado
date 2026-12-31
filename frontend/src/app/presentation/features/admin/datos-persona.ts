import { Component, input } from '@angular/core';
import { UsuarioResponse } from '../../../domain/models/usuario.model';
import { LegiblePipe } from '../../shared/pipes/texto.pipes';

@Component({
  selector: 'app-datos-persona',
  imports: [LegiblePipe],
  template: `
    @let u = persona();
    <div class="grid sm:grid-cols-2 lg:grid-cols-3 gap-5">
      <div><p class="text-xs text-on-surface-variant">Nombre</p><p class="font-semibold">{{ u.nombreCompleto }}</p></div>
      <div><p class="text-xs text-on-surface-variant">CI</p><p class="font-semibold">{{ u.ci }}{{ u.ciExtension ? ' ' + u.ciExtension : '' }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Correo</p><p class="font-semibold">{{ u.correo }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Edad</p><p class="font-semibold">{{ u.edad }} años</p></div>
      <div><p class="text-xs text-on-surface-variant">Género</p><p class="font-semibold">{{ u.genero | legible }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Nivel educativo</p><p class="font-semibold">{{ u.nivelEducativo | legible }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Autoidentificación</p><p class="font-semibold">{{ u.autoidentificacionEtnica || '—' }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Estado civil</p><p class="font-semibold">{{ (u.estadoCivil | legible) || '—' }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Lugar de nacimiento</p><p class="font-semibold">{{ u.ciudadNacimiento }}{{ u.paisNacimiento ? ', ' + u.paisNacimiento : '' }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Provincia de nacimiento</p><p class="font-semibold">{{ u.provinciaNacimiento || '—' }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Ciudad actual de residencia</p><p class="font-semibold">{{ u.ciudad }}{{ u.pais ? ', ' + u.pais : '' }}</p></div>
      <div><p class="text-xs text-on-surface-variant">Dirección de domicilio</p><p class="font-semibold">{{ u.direccionDomicilio || '—' }}</p></div>
      @if (u.carreras && u.carreras.length > 0) {
        <div class="sm:col-span-2 lg:col-span-3">
          <p class="text-xs text-on-surface-variant">Carrera o profesión</p>
          <p class="font-semibold">{{ u.carreras.join(', ') }}</p>
        </div>
      }
    </div>
  `,
})
export class DatosPersonaComponent {
  persona = input.required<UsuarioResponse>();
}
