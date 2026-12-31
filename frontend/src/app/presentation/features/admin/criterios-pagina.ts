import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProgramaCriteriosComponent } from './programa-form/criterios';

/** Los criterios son comunes a todos los programas: se pueden definir antes de crear el primero. */
@Component({
  selector: 'app-criterios-pagina',
  imports: [RouterLink, ProgramaCriteriosComponent],
  template: `
  <div class="max-w-4xl mx-auto">
    <a routerLink="/admin/configuracion" class="text-primary font-semibold hover:underline">Configuración</a>
    <div class="mt-3 bg-white rounded-xl border border-outline-variant p-6 sm:p-8"><app-programa-criterios /></div>
  </div>
  `,
})
export class CriteriosPaginaComponent {}
