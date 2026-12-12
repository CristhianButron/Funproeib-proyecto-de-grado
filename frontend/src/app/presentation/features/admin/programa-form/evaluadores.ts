import { Component, OnInit, input, signal } from '@angular/core';
import { UsuarioService } from '../../../../application/services/usuario.service';
import { ProgramaService } from '../../../../application/services/programa.service';
import { ToastService } from '../../../shared/services/toast.service';
import { UsuarioResponse } from '../../../../domain/models/usuario.model';
import { SeccionEncabezadoComponent } from './seccion-encabezado';

@Component({
  selector: 'app-programa-evaluadores',
  imports: [SeccionEncabezadoComponent],
  template: `
  <section>
    <app-seccion-encabezado icono="groups" titulo="Evaluadores asignados">Opcional: si no marcas a nadie, cualquier evaluador con permiso de Evaluaciones puede ver y calificar este programa. Si marcas a uno o más, solo ellos podrán.</app-seccion-encabezado>
    <div class="space-y-2 my-6 max-w-2xl">
      @for (e of evaluadores(); track e.id) {
        <label class="flex items-center justify-between gap-3 rounded-xl border border-outline-variant px-5 py-3 cursor-pointer hover:bg-surface-low transition-colors">
          <span class="text-sm font-medium text-on-surface">{{ e.nombreCompleto }}</span>
          <input type="checkbox" [checked]="tieneEvaluadorAsignado(e.id)" (change)="alternarEvaluador(e.id)"
            [disabled]="guardandoEvaluadores()" class="w-5 h-5 accent-primary" />
        </label>
      } @empty { <p class="text-sm text-on-surface-variant italic">No hay cuentas EVALUADOR registradas.</p> }
    </div>
  </section>
  `,
})
export class ProgramaEvaluadoresComponent implements OnInit {
  idPrograma = input.required<number>();
  evaluadores = signal<UsuarioResponse[]>([]);
  evaluadoresAsignados = signal<number[]>([]);
  guardandoEvaluadores = signal(false);

  constructor(private programaService: ProgramaService, private usuarioService: UsuarioService, private toast: ToastService) {}

  ngOnInit(): void {
    this.usuarioService.listarTodos().subscribe(u => this.evaluadores.set(u.filter(x => x.rol === 'EVALUADOR')));
    this.programaService.evaluadoresAsignados(this.idPrograma()).subscribe(lista => this.evaluadoresAsignados.set(lista.map(u => u.id)));
  }

  tieneEvaluadorAsignado(idEvaluador: number): boolean {
    return this.evaluadoresAsignados().includes(idEvaluador);
  }

  // El endpoint reemplaza TODA la asignación del programa: cada click manda la lista completa, no solo el id que cambió.
  alternarEvaluador(idEvaluador: number): void {
    const idPrograma = this.idPrograma();
    const actuales = this.evaluadoresAsignados();
    const nuevos = actuales.includes(idEvaluador) ? actuales.filter(x => x !== idEvaluador) : [...actuales, idEvaluador];
    this.guardandoEvaluadores.set(true);
    this.programaService.actualizarEvaluadoresAsignados(idPrograma, nuevos).subscribe({
      next: () => { this.evaluadoresAsignados.set(nuevos); this.guardandoEvaluadores.set(false); },
      error: (err) => { this.guardandoEvaluadores.set(false); this.toast.notificar(err.mensaje || 'No se pudo actualizar la asignación', true); },
    });
  }
}
