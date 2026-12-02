import { Component, OnInit, Signal, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { UsuarioService } from '../../core/services/usuario.service';
import { AuthService } from '../../core/services/auth.service';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { ToastService } from '../../core/services/toast.service';
import { ProgramaService } from '../../core/services/programa.service';
import { PasswordRequisitosComponent } from '../../core/components/password-requisitos.component';
import { Permiso, RolUsuario, UsuarioCrearRequest, UsuarioEditarBasicoRequest, UsuarioResponse } from '../../core/models/usuario.model';
import { ProgramaResponse } from '../../core/models/programa.model';

const TAMANO_PAGINA = 20;
const DEBOUNCE_BUSQUEDA_MS = 400;

interface FilaPermiso {
  titulo: string;
  ver: Permiso;
  editar?: Permiso;
}

const FILAS_PERMISOS: FilaPermiso[] = [
  { titulo: 'Postulantes', ver: 'POSTULANTES_VER', editar: 'POSTULANTES_EDITAR' },
  { titulo: 'Beneficiarios', ver: 'BENEFICIARIOS_VER', editar: 'BENEFICIARIOS_EDITAR' },
  { titulo: 'Programas', ver: 'PROGRAMAS_VER', editar: 'PROGRAMAS_EDITAR' },
  { titulo: 'Evaluaciones', ver: 'EVALUACIONES_VER', editar: 'EVALUACIONES_EDITAR' },
  { titulo: 'Reportes', ver: 'REPORTES_VER' },
];

// Mismo conjunto que UsuarioServiceImpl.PERMISOS_DEFAULT_EVALUADOR en el backend:
// el comportamiento monolítico que tenía cualquier evaluador antes de este cambio.
// Programas queda desmarcado porque es una capacidad nueva, nunca otorgada antes.
const PERMISOS_DEFAULT_EVALUADOR: Permiso[] = [
  'POSTULANTES_VER', 'POSTULANTES_EDITAR',
  'BENEFICIARIOS_VER', 'BENEFICIARIOS_EDITAR',
  'EVALUACIONES_VER', 'EVALUACIONES_EDITAR',
  'REPORTES_VER',
];

@Component({
  selector: 'app-usuarios-admin',
  imports: [FormsModule, RouterLink, PasswordRequisitosComponent],
  template: `
  <div>
    <div class="mb-6 flex items-center justify-between flex-wrap gap-3">
      <div>
        <h1 class="text-3xl font-extrabold text-primary-dark">Gestión de usuarios</h1>
        <p class="text-on-surface-variant">Crea cuentas, edita datos, cambia el rol o activa/desactiva cualquiera.</p>
      </div>
      <button (click)="abrirCrear()" class="px-5 py-3 rounded-xl bg-primary text-white font-bold hover:bg-primary-dark transition-colors flex items-center gap-2 shadow-card">
        <span class="material-symbols-outlined">person_add</span> Crear usuario
      </button>
    </div>

    <div class="bg-white rounded-xl shadow-card border border-outline-variant p-4 mb-6 flex flex-wrap items-center gap-3">
      <span class="material-symbols-outlined text-primary">search</span>
      <input [ngModel]="busqueda" (ngModelChange)="onBuscarChange($event)" class="campo max-w-xs" placeholder="Buscar por nombre, correo o CI..." />
      <select [ngModel]="filtroRol" (ngModelChange)="onFiltroRolChange($event)" class="campo max-w-[200px]">
        <option value="">Todos los roles</option>
        <option value="ADMIN">Administrador</option>
        <option value="EVALUADOR">Evaluador</option>
        <option value="POSTULANTE">Postulante</option>
      </select>
    </div>

    <div class="bg-white rounded-xl shadow-card border border-outline-variant overflow-hidden">
      @if (cargando()) {
        <p class="p-6 text-on-surface-variant">Cargando...</p>
      } @else {
        <div class="overflow-x-auto">
        <table class="w-full text-left">
          <thead class="bg-surface-low">
            <tr>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Usuario</th>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">CI</th>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Correo verificado</th>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Identidad</th>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase">Rol</th>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase text-right">Estado</th>
              <th class="px-6 py-3 text-xs font-bold text-on-surface-variant uppercase text-right">Acciones</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-outline-variant">
            @for (u of usuarios(); track u.id) {
              <tr class="hover:bg-surface-low transition-colors">
                <td class="px-6 py-4">
                  <p class="font-semibold text-sm text-on-surface">{{ u.nombreCompleto }}{{ esUsuarioActual(u) ? ' (tú)' : '' }}</p>
                  <p class="text-xs text-on-surface-variant">{{ u.correo }}</p>
                </td>
                <td class="px-6 py-4 text-sm">{{ u.ci }}{{ u.ciExtension ? ' ' + u.ciExtension : '' }}</td>
                <td class="px-6 py-4">
                  <span class="px-2 py-1 rounded-full text-xs font-bold" [class]="u.emailVerificado ? 'bg-secondary-light text-on-secondary-container' : 'bg-surface-high text-on-surface-variant'">
                    {{ u.emailVerificado ? 'Verificado' : 'Pendiente' }}
                  </span>
                </td>
                <td class="px-6 py-4">
                  @if (u.identidadVerificada) {
                    <span class="px-2 py-1 rounded-full text-xs font-bold bg-secondary-light text-on-secondary-container">Verificada</span>
                  } @else {
                    <a [routerLink]="['/admin/usuarios', u.id]" class="px-2 py-1 rounded-full text-xs font-bold bg-primary-fixed text-primary hover:opacity-80 transition-colors flex items-center gap-1 w-fit">
                      <span class="material-symbols-outlined text-[14px]">fingerprint</span> Revisar
                    </a>
                  }
                </td>
                <td class="px-6 py-4">
                  <select class="campo max-w-[180px]" [ngModel]="u.rol" [disabled]="esUsuarioActual(u)"
                    (ngModelChange)="cambiarRol(u, $event)">
                    <option value="ADMIN">Administrador</option>
                    <option value="EVALUADOR">Evaluador</option>
                    <option value="POSTULANTE">Postulante</option>
                  </select>
                </td>
                <td class="px-6 py-4 text-right">
                  <button (click)="alternarActivo(u)" [disabled]="esUsuarioActual(u)"
                    class="px-3 py-1.5 rounded-full text-xs font-bold transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
                    [class]="u.activo ? 'bg-secondary-light text-on-secondary-container hover:opacity-80' : 'bg-error-container text-on-error-container hover:opacity-80'">
                    {{ u.activo ? 'Activo' : 'Inactivo' }}
                  </button>
                </td>
                <td class="px-6 py-4 text-right">
                  <div class="flex items-center justify-end gap-1">
                    @if (u.rol !== 'ADMIN') {
                      <button (click)="abrirCambiarPassword(u)" class="p-1.5 rounded-lg text-on-surface-variant hover:bg-surface-high transition-colors"
                        title="Cambiar contraseña" aria-label="Cambiar contraseña del usuario">
                        <span class="material-symbols-outlined text-[20px]">key</span>
                      </button>
                    }
                    <button (click)="abrirEditar(u)" class="p-1.5 rounded-lg text-on-surface-variant hover:bg-surface-high transition-colors"
                      title="Editar datos" aria-label="Editar datos del usuario">
                      <span class="material-symbols-outlined text-[20px]">edit</span>
                    </button>
                    <button (click)="eliminar(u)" [disabled]="esUsuarioActual(u)"
                      class="p-1.5 rounded-lg text-error hover:bg-error-container transition-colors disabled:opacity-30 disabled:cursor-not-allowed"
                      title="Eliminar cuenta" aria-label="Eliminar cuenta">
                      <span class="material-symbols-outlined text-[20px]">delete</span>
                    </button>
                  </div>
                </td>
              </tr>
            } @empty {
              <tr><td colspan="7" class="px-6 py-10 text-center text-on-surface-variant">No se encontraron usuarios.</td></tr>
            }
          </tbody>
        </table>
        </div>
        <div class="flex items-center justify-between gap-3 px-6 py-3 border-t border-outline-variant text-sm text-on-surface-variant">
          <span>{{ totalElementos() }} usuario{{ totalElementos() === 1 ? '' : 's' }} en total</span>
          @if (totalPaginas() > 1) {
            <div class="flex items-center gap-3">
              <button (click)="irAPagina(pagina() - 1)" [disabled]="pagina() === 0"
                class="px-3 py-1.5 rounded-lg font-semibold hover:bg-surface-high transition-colors disabled:opacity-40 disabled:cursor-not-allowed">
                Anterior
              </button>
              <span>Página {{ pagina() + 1 }} de {{ totalPaginas() }}</span>
              <button (click)="irAPagina(pagina() + 1)" [disabled]="pagina() + 1 >= totalPaginas()"
                class="px-3 py-1.5 rounded-lg font-semibold hover:bg-surface-high transition-colors disabled:opacity-40 disabled:cursor-not-allowed">
                Siguiente
              </button>
            </div>
          }
        </div>
      }
    </div>
  </div>

  <!-- Modal crear -->
  @if (modalCrear()) {
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4" (click)="modalCrear.set(false)">
      <div class="bg-white w-full max-w-lg rounded-2xl shadow-xl overflow-hidden" (click)="$event.stopPropagation()">
        <div class="bg-primary text-white px-6 py-4 flex items-center justify-between">
          <h2 class="font-bold text-lg flex items-center gap-2"><span class="material-symbols-outlined">person_add</span> Crear usuario</h2>
          <button (click)="modalCrear.set(false)" aria-label="Cerrar"><span class="material-symbols-outlined">close</span></button>
        </div>
        <div class="p-6 space-y-4">
          <p class="text-xs text-on-surface-variant">
            La cuenta queda activa de inmediato con una contraseña temporal que se le envía por correo; deberá cambiarla en su primer ingreso.
          </p>
          <div class="grid grid-cols-2 gap-4">
            <div class="col-span-2">
              <label class="block text-sm font-semibold mb-1">Nombre *</label>
              <input [(ngModel)]="formCrear.nombre" class="campo uppercase" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">Apellido paterno *</label>
              <input [(ngModel)]="formCrear.apellidoPaterno" class="campo uppercase" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">Apellido materno</label>
              <input [(ngModel)]="formCrear.apellidoMaterno" class="campo uppercase" />
            </div>
            <div class="col-span-2">
              <label class="block text-sm font-semibold mb-1">Correo *</label>
              <input type="email" [(ngModel)]="formCrear.correo" class="campo" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">CI *</label>
              <input [(ngModel)]="formCrear.ci" class="campo" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">Extensión</label>
              <input [(ngModel)]="formCrear.ciExtension" class="campo uppercase" placeholder="LP, CB..." />
            </div>
            <div class="col-span-2">
              <label class="block text-sm font-semibold mb-1">Rol *</label>
              <select [(ngModel)]="formCrear.rol" class="campo">
                <option value="EVALUADOR">Evaluador</option>
                <option value="ADMIN">Administrador</option>
                <option value="POSTULANTE">Postulante</option>
              </select>
            </div>
            @if (formCrear.rol === 'EVALUADOR') {
              <div class="col-span-2">
                <label class="block text-sm font-semibold mb-2">Permisos del evaluador</label>
                <div class="rounded-lg border border-outline-variant divide-y divide-outline-variant overflow-hidden">
                  @for (fila of filasPermisos; track fila.titulo) {
                    <div class="flex items-center justify-between px-3 py-2.5 text-sm bg-white">
                      <span class="font-medium text-on-surface">{{ fila.titulo }}</span>
                      <div class="flex items-center gap-1.5 rounded-full bg-surface p-0.5">
                        <button type="button" (click)="alternarVer(formCrear.permisos!, fila)"
                          class="px-3 py-1 rounded-full text-xs font-bold transition-colors"
                          [class]="tienePermiso(formCrear.permisos!, fila.ver) ? 'bg-primary text-white shadow-sm' : 'text-on-surface-variant hover:bg-surface-high'">
                          Ver
                        </button>
                        @if (fila.editar) {
                          <button type="button" (click)="alternarEditar(formCrear.permisos!, fila)"
                            class="px-3 py-1 rounded-full text-xs font-bold transition-colors"
                            [class]="tienePermiso(formCrear.permisos!, fila.editar) ? 'bg-secondary text-white shadow-sm' : 'text-on-surface-variant hover:bg-surface-high'">
                            Editar
                          </button>
                        }
                      </div>
                    </div>
                  }
                </div>
              </div>
              <div class="col-span-2">
                <label class="block text-sm font-semibold mb-2">Programas asignados</label>
                <p class="text-xs text-on-surface-variant mb-2">Sin marcar ninguno, el evaluador ve todos los programas (sin restricción).</p>
                <div class="rounded-lg border border-outline-variant divide-y divide-outline-variant overflow-hidden max-h-40 overflow-y-auto">
                  @for (p of programas(); track p.id) {
                    <label class="flex items-center gap-2 px-3 py-2 text-sm bg-white cursor-pointer hover:bg-surface-low">
                      <input type="checkbox" [checked]="tieneProgramaAsignado(formCrear.programasAsignados!, p.id)"
                        (change)="alternarProgramaAsignado(formCrear.programasAsignados!, p.id)" />
                      {{ p.nombre }}
                    </label>
                  } @empty {
                    <p class="px-3 py-2 text-xs text-on-surface-variant italic">No hay programas creados todavía.</p>
                  }
                </div>
              </div>
            }
          </div>
        </div>
        <div class="bg-surface-low px-6 py-4 flex justify-end gap-3">
          <button (click)="modalCrear.set(false)" class="px-5 py-2 rounded-lg font-semibold text-on-surface-variant hover:bg-surface-high transition-colors">Cancelar</button>
          <button (click)="crear()" [disabled]="guardando()" class="px-5 py-2 rounded-lg font-bold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50">
            {{ guardando() ? 'Creando...' : 'Crear usuario' }}
          </button>
        </div>
      </div>
    </div>
  }

  <!-- Modal editar -->
  @if (usuarioEditando(); as ue) {
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4" (click)="usuarioEditando.set(null)">
      <div class="bg-white w-full max-w-lg rounded-2xl shadow-xl overflow-hidden" (click)="$event.stopPropagation()">
        <div class="bg-primary text-white px-6 py-4 flex items-center justify-between">
          <h2 class="font-bold text-lg flex items-center gap-2"><span class="material-symbols-outlined">edit</span> Editar datos de {{ ue.nombreCompleto }}</h2>
          <button (click)="usuarioEditando.set(null)" aria-label="Cerrar"><span class="material-symbols-outlined">close</span></button>
        </div>
        <div class="p-6 space-y-4">
          <div class="grid grid-cols-2 gap-4">
            <div class="col-span-2">
              <label class="block text-sm font-semibold mb-1">Nombre *</label>
              <input [(ngModel)]="formEditar.nombre" class="campo uppercase" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">Apellido paterno *</label>
              <input [(ngModel)]="formEditar.apellidoPaterno" class="campo uppercase" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">Apellido materno</label>
              <input [(ngModel)]="formEditar.apellidoMaterno" class="campo uppercase" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">CI *</label>
              <input [(ngModel)]="formEditar.ci" class="campo" />
            </div>
            <div>
              <label class="block text-sm font-semibold mb-1">Extensión</label>
              <input [(ngModel)]="formEditar.ciExtension" class="campo uppercase" placeholder="LP, CB..." />
            </div>
            @if (ue.rol === 'EVALUADOR') {
              <div class="col-span-2">
                <label class="block text-sm font-semibold mb-2">Permisos del evaluador</label>
                <div class="rounded-lg border border-outline-variant divide-y divide-outline-variant overflow-hidden">
                  @for (fila of filasPermisos; track fila.titulo) {
                    <div class="flex items-center justify-between px-3 py-2.5 text-sm bg-white">
                      <span class="font-medium text-on-surface">{{ fila.titulo }}</span>
                      <div class="flex items-center gap-1.5 rounded-full bg-surface p-0.5">
                        <button type="button" (click)="alternarVer(permisosEditar, fila)"
                          class="px-3 py-1 rounded-full text-xs font-bold transition-colors"
                          [class]="tienePermiso(permisosEditar, fila.ver) ? 'bg-primary text-white shadow-sm' : 'text-on-surface-variant hover:bg-surface-high'">
                          Ver
                        </button>
                        @if (fila.editar) {
                          <button type="button" (click)="alternarEditar(permisosEditar, fila)"
                            class="px-3 py-1 rounded-full text-xs font-bold transition-colors"
                            [class]="tienePermiso(permisosEditar, fila.editar) ? 'bg-secondary text-white shadow-sm' : 'text-on-surface-variant hover:bg-surface-high'">
                            Editar
                          </button>
                        }
                      </div>
                    </div>
                  }
                </div>
              </div>
              <div class="col-span-2">
                <label class="block text-sm font-semibold mb-2">Programas asignados</label>
                <p class="text-xs text-on-surface-variant mb-2">Sin marcar ninguno, el evaluador ve todos los programas (sin restricción).</p>
                <div class="rounded-lg border border-outline-variant divide-y divide-outline-variant overflow-hidden max-h-40 overflow-y-auto">
                  @for (p of programas(); track p.id) {
                    <label class="flex items-center gap-2 px-3 py-2 text-sm bg-white cursor-pointer hover:bg-surface-low">
                      <input type="checkbox" [checked]="tieneProgramaAsignado(programasEditar, p.id)"
                        (change)="alternarProgramaAsignado(programasEditar, p.id)" />
                      {{ p.nombre }}
                    </label>
                  } @empty {
                    <p class="px-3 py-2 text-xs text-on-surface-variant italic">No hay programas creados todavía.</p>
                  }
                </div>
              </div>
            }
          </div>
        </div>
        <div class="bg-surface-low px-6 py-4 flex justify-end gap-3">
          <button (click)="usuarioEditando.set(null)" class="px-5 py-2 rounded-lg font-semibold text-on-surface-variant hover:bg-surface-high transition-colors">Cancelar</button>
          <button (click)="guardarEdicion()" [disabled]="guardando()" class="px-5 py-2 rounded-lg font-bold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50">
            {{ guardando() ? 'Guardando...' : 'Guardar cambios' }}
          </button>
        </div>
      </div>
    </div>
  }

  <!-- Modal cambiar contraseña -->
  @if (usuarioCambiandoPassword(); as uc) {
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4" (click)="usuarioCambiandoPassword.set(null)">
      <div class="bg-white w-full max-w-md rounded-2xl shadow-xl overflow-hidden" (click)="$event.stopPropagation()">
        <div class="bg-primary text-white px-6 py-4 flex items-center justify-between">
          <h2 class="font-bold text-lg flex items-center gap-2"><span class="material-symbols-outlined">key</span> Cambiar contraseña de {{ uc.nombreCompleto }}</h2>
          <button (click)="usuarioCambiandoPassword.set(null)" aria-label="Cerrar"><span class="material-symbols-outlined">close</span></button>
        </div>
        <div class="p-6 space-y-3">
          <p class="text-xs text-on-surface-variant">
            La persona podrá usar esta contraseña de inmediato para iniciar sesión, sin que se le pida cambiarla. Útil si olvidó la suya.
          </p>
          <div>
            <label class="block text-sm font-semibold mb-1">Nueva contraseña *</label>
            <div class="relative">
              <input [type]="mostrarPasswordAdmin() ? 'text' : 'password'" [(ngModel)]="nuevaPasswordAdmin" class="campo campo-password" placeholder="Mínimo 8 caracteres, con mayúscula, número y símbolo" />
              <button type="button" (click)="mostrarPasswordAdmin.set(!mostrarPasswordAdmin())" class="toggle-password" [attr.aria-label]="mostrarPasswordAdmin() ? 'Ocultar contraseña' : 'Mostrar contraseña'">
                <span class="material-symbols-outlined text-[20px]">{{ mostrarPasswordAdmin() ? 'visibility_off' : 'visibility' }}</span>
              </button>
            </div>
            <app-password-requisitos [password]="nuevaPasswordAdmin" />
          </div>
        </div>
        <div class="bg-surface-low px-6 py-4 flex justify-end gap-3">
          <button (click)="usuarioCambiandoPassword.set(null)" class="px-5 py-2 rounded-lg font-semibold text-on-surface-variant hover:bg-surface-high transition-colors">Cancelar</button>
          <button (click)="guardarPasswordAdmin()" [disabled]="guardando()" class="px-5 py-2 rounded-lg font-bold bg-primary text-white hover:bg-primary-dark transition-colors disabled:opacity-50">
            {{ guardando() ? 'Guardando...' : 'Cambiar contraseña' }}
          </button>
        </div>
      </div>
    </div>
  }
  `,
  styles: [`
    .campo { width:100%; padding:.5rem .7rem; border:1px solid #c5c5d3; border-radius:.5rem; outline:none; font-size:.875rem; }
    .campo:focus { border-color:#1d4e74; box-shadow:0 0 0 2px rgba(29,78,116,.2); }
    .campo:disabled { background:#f2f2f5; color:#9ca3af; }
    .campo-password { padding-right: 2.75rem; }
    .toggle-password { position:absolute; right:.6rem; top:50%; transform:translateY(-50%); color:#6b7280; }
    .toggle-password:hover { color:#1d4e74; }
  `],
})
export class UsuariosAdminComponent implements OnInit {
  usuarios = signal<UsuarioResponse[]>([]);
  cargando = signal(true);
  guardando = signal(false);
  readonly mensaje: Signal<string | null>;
  readonly mensajeError: Signal<boolean>;

  modalCrear = signal(false);
  formCrear: UsuarioCrearRequest = this.crearVacio();

  usuarioEditando = signal<UsuarioResponse | null>(null);
  formEditar: UsuarioEditarBasicoRequest = { nombre: '', apellidoPaterno: '', apellidoMaterno: '', ci: '', ciExtension: '' };
  permisosEditar: Permiso[] = [];
  programasEditar: number[] = [];
  programas = signal<ProgramaResponse[]>([]);

  usuarioCambiandoPassword = signal<UsuarioResponse | null>(null);
  nuevaPasswordAdmin = '';
  mostrarPasswordAdmin = signal(false);

  readonly filasPermisos = FILAS_PERMISOS;

  busqueda = '';
  filtroRol: RolUsuario | '' = '';
  pagina = signal(0);
  totalPaginas = signal(0);
  totalElementos = signal(0);
  private busquedaTimeout?: ReturnType<typeof setTimeout>;

  constructor(
    private usuarioService: UsuarioService,
    private auth: AuthService,
    private confirmDialog: ConfirmDialogService,
    private toast: ToastService,
    private programaService: ProgramaService,
  ) {
    this.mensaje = toast.mensaje;
    this.mensajeError = toast.esError;
  }

  ngOnInit(): void {
    this.cargar();
    this.programaService.listarTodos().subscribe(p => this.programas.set(p));
  }

  cargar(): void {
    this.cargando.set(true);
    this.usuarioService.listarPaginado(this.pagina(), TAMANO_PAGINA, this.busqueda, this.filtroRol || undefined).subscribe({
      next: (res) => {
        this.usuarios.set(res.contenido);
        this.totalPaginas.set(res.totalPaginas);
        this.totalElementos.set(res.totalElementos);
        this.cargando.set(false);
      },
      error: () => { this.cargando.set(false); this.notificar('No se pudo cargar la lista de usuarios. Intenta de nuevo en unos segundos.', true); },
    });
  }

  irAPagina(pagina: number): void {
    if (pagina < 0 || pagina >= this.totalPaginas()) return;
    this.pagina.set(pagina);
    this.cargar();
  }

  // Debounce simple para no disparar una consulta por cada tecla.
  onBuscarChange(valor: string): void {
    this.busqueda = valor;
    clearTimeout(this.busquedaTimeout);
    this.busquedaTimeout = setTimeout(() => { this.pagina.set(0); this.cargar(); }, DEBOUNCE_BUSQUEDA_MS);
  }

  onFiltroRolChange(valor: RolUsuario | ''): void {
    this.filtroRol = valor;
    this.pagina.set(0);
    this.cargar();
  }

  esUsuarioActual(u: UsuarioResponse): boolean {
    return u.id === this.auth.usuario()?.id;
  }

  private crearVacio(): UsuarioCrearRequest {
    return { nombre: '', apellidoPaterno: '', apellidoMaterno: '', correo: '', ci: '', ciExtension: '', rol: 'EVALUADOR', permisos: [...PERMISOS_DEFAULT_EVALUADOR], programasAsignados: [] };
  }

  tieneProgramaAsignado(lista: number[], idPrograma: number): boolean {
    return lista.includes(idPrograma);
  }

  alternarProgramaAsignado(lista: number[], idPrograma: number): void {
    const idx = lista.indexOf(idPrograma);
    if (idx !== -1) lista.splice(idx, 1);
    else lista.push(idPrograma);
  }

  tienePermiso(lista: Permiso[], permiso: Permiso): boolean {
    return lista.includes(permiso);
  }

  // Desmarcar Ver también desmarca Editar: no tiene sentido editar algo que no se puede ver.
  alternarVer(lista: Permiso[], fila: FilaPermiso): void {
    if (this.tienePermiso(lista, fila.ver)) {
      lista.splice(lista.indexOf(fila.ver), 1);
      if (fila.editar) {
        const idxEditar = lista.indexOf(fila.editar);
        if (idxEditar !== -1) lista.splice(idxEditar, 1);
      }
    } else {
      lista.push(fila.ver);
    }
  }

  // Marcar Editar implica marcar Ver.
  alternarEditar(lista: Permiso[], fila: FilaPermiso): void {
    if (!fila.editar) return;
    if (this.tienePermiso(lista, fila.editar)) {
      lista.splice(lista.indexOf(fila.editar), 1);
    } else {
      lista.push(fila.editar);
      if (!this.tienePermiso(lista, fila.ver)) lista.push(fila.ver);
    }
  }

  abrirCrear(): void {
    this.formCrear = this.crearVacio();
    this.modalCrear.set(true);
  }

  crear(): void {
    if (!this.formCrear.nombre.trim() || !this.formCrear.apellidoPaterno.trim() || !this.formCrear.correo.trim() || !this.formCrear.ci.trim()) {
      this.notificar('Completa los campos obligatorios', true);
      return;
    }
    this.guardando.set(true);
    this.usuarioService.crear(this.formCrear).subscribe({
      next: (creado) => {
        this.guardando.set(false);
        this.modalCrear.set(false);
        this.pagina.set(0);
        this.cargar();
        this.notificar(`Cuenta de ${creado.nombreCompleto} creada. Se le envió la contraseña temporal por correo.`, false);
      },
      error: (err) => { this.guardando.set(false); this.notificar(err.error?.mensaje || 'No se pudo crear el usuario', true); },
    });
  }

  abrirEditar(u: UsuarioResponse): void {
    this.formEditar = { nombre: u.nombre, apellidoPaterno: u.apellidoPaterno, apellidoMaterno: u.apellidoMaterno ?? '', ci: u.ci, ciExtension: u.ciExtension ?? '' };
    // u.permisos ya viene resuelto por el backend (permisosEfectivos): si nunca
    // se configuró, ya trae los defaults marcados, no un array vacío.
    this.permisosEditar = [...(u.permisos ?? [])];
    // A diferencia de permisos, acá sí viene tal cual (sin default):
    // vacío significa literalmente "sin restricción".
    this.programasEditar = [...(u.programasAsignados ?? [])];
    this.usuarioEditando.set(u);
  }

  guardarEdicion(): void {
    const u = this.usuarioEditando();
    if (!u) return;
    if (!this.formEditar.nombre.trim() || !this.formEditar.apellidoPaterno.trim() || !this.formEditar.ci.trim()) {
      this.notificar('Completa los campos obligatorios', true);
      return;
    }
    this.guardando.set(true);
    this.usuarioService.editarDatosBasicos(u.id, this.formEditar).subscribe({
      next: (actualizado) => {
        if (u.rol !== 'EVALUADOR') {
          this.finalizarEdicion(actualizado);
          return;
        }
        this.usuarioService.actualizarPermisos(u.id, this.permisosEditar).subscribe({
          next: () => {
            this.usuarioService.actualizarProgramasAsignados(u.id, this.programasEditar).subscribe({
              next: (conTodo) => this.finalizarEdicion(conTodo),
              error: (err) => { this.guardando.set(false); this.notificar(err.error?.mensaje || 'Los permisos se guardaron, pero no se pudieron actualizar los programas asignados', true); },
            });
          },
          error: (err) => { this.guardando.set(false); this.notificar(err.error?.mensaje || 'Los datos se guardaron, pero no se pudieron actualizar los permisos', true); },
        });
      },
      error: (err) => { this.guardando.set(false); this.notificar(err.error?.mensaje || 'No se pudo actualizar los datos', true); },
    });
  }

  private finalizarEdicion(actualizado: UsuarioResponse): void {
    this.guardando.set(false);
    this.usuarioEditando.set(null);
    this.usuarios.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
    this.notificar(`Datos de ${actualizado.nombreCompleto} actualizados`, false);
  }

  // Solo para EVALUADOR/POSTULANTE (el backend rechaza otro ADMIN, ver
  // UsuarioServiceImpl.cambiarPasswordAdmin): para cuando la persona olvidó
  // su contraseña. No pide la actual.
  abrirCambiarPassword(u: UsuarioResponse): void {
    this.nuevaPasswordAdmin = '';
    this.mostrarPasswordAdmin.set(false);
    this.usuarioCambiandoPassword.set(u);
  }

  guardarPasswordAdmin(): void {
    const u = this.usuarioCambiandoPassword();
    if (!u) return;
    if (!this.nuevaPasswordAdmin.trim()) {
      this.notificar('Escribe la nueva contraseña', true);
      return;
    }
    this.guardando.set(true);
    this.usuarioService.cambiarPasswordAdmin(u.id, { contrasenaNueva: this.nuevaPasswordAdmin }).subscribe({
      next: () => {
        this.guardando.set(false);
        this.usuarioCambiandoPassword.set(null);
        this.notificar(`Contraseña de ${u.nombreCompleto} actualizada`, false);
      },
      error: (err) => { this.guardando.set(false); this.notificar(err.error?.mensaje || 'No se pudo cambiar la contraseña', true); },
    });
  }

  // A diferencia de activo/inactivo (reversible con un clic), cambiar el rol
  // de alguien a ADMIN le da acceso total al sistema: por eso sí pide
  // confirmación, aunque el <select> en sí no tenga fricción.
  async cambiarRol(u: UsuarioResponse, nuevoRol: RolUsuario): Promise<void> {
    if (nuevoRol === u.rol) return;
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Cambiar rol',
      mensaje: `¿Cambiar el rol de ${u.nombreCompleto} de ${u.rol} a ${nuevoRol}?`,
      textoConfirmar: 'Cambiar rol',
      peligroso: nuevoRol === 'ADMIN',
    });
    if (!confirmado) return;

    this.usuarioService.cambiarRol(u.id, nuevoRol).subscribe({
      next: (actualizado) => {
        this.usuarios.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
        this.notificar(`Rol de ${actualizado.nombreCompleto} actualizado a ${nuevoRol}`, false);
      },
      error: (err) => this.notificar(err.error?.mensaje || 'No se pudo cambiar el rol', true),
    });
  }

  alternarActivo(u: UsuarioResponse): void {
    this.usuarioService.cambiarActivo(u.id, !u.activo).subscribe({
      next: (actualizado) => {
        this.usuarios.update(l => l.map(x => x.id === actualizado.id ? actualizado : x));
        this.notificar(`${actualizado.nombreCompleto} ahora está ${actualizado.activo ? 'activo' : 'inactivo'}`, false);
      },
      error: (err) => this.notificar(err.error?.mensaje || 'No se pudo cambiar el estado', true),
    });
  }

  // Distinto de rechazarIdentidad (ahora en la ficha de usuario): esto es una baja administrativa normal
  // (sin correo de aviso), por eso también pide confirmación fuerte. Activo
  // /inactivo sigue siendo la forma de suspender sin perder el historial.
  async eliminar(u: UsuarioResponse): Promise<void> {
    const confirmado = await this.confirmDialog.confirmar({
      titulo: 'Eliminar cuenta',
      mensaje: `¿Eliminar la cuenta de ${u.nombreCompleto}?\n\n` +
        'Esta acción borra PERMANENTEMENTE la cuenta y todas sus postulaciones. No se puede deshacer. ' +
        'Si solo quieres que deje de usar el sistema sin perder su historial, usa el botón Activo/Inactivo en vez de esto.',
      textoConfirmar: 'Eliminar cuenta',
      peligroso: true,
    });
    if (!confirmado) return;

    this.usuarioService.eliminar(u.id).subscribe({
      next: () => {
        this.cargar();
        this.notificar(`Cuenta de ${u.nombreCompleto} eliminada.`, false);
      },
      error: (err) => this.notificar(err.error?.mensaje || 'No se pudo eliminar la cuenta', true),
    });
  }

  private notificar(msg: string, error: boolean): void {
    this.toast.notificar(msg, error);
  }
}
