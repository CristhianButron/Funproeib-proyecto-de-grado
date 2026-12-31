import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { RouterLink, RouterOutlet, Router } from '@angular/router';
import { AuthService } from '../../../application/services/auth.service';
import { UsuarioService } from '../../../application/services/usuario.service';

interface ItemMenu { ruta: string; label: string; icono: string; incluye?: string[]; }

@Component({
  selector: 'app-admin-layout',
  imports: [RouterLink, RouterOutlet],
  template: `
  <div class="min-h-screen flex bg-surface">
    <!-- Fondo oscuro para cerrar el menú al tocar afuera, solo en móvil/tablet -->
    @if (sidebarAbierto()) {
      <div class="fixed inset-0 bg-black/50 z-30 lg:hidden" (click)="sidebarAbierto.set(false)"></div>
    }

    <!-- Sidebar: oculto fuera de pantalla en móvil, siempre visible desde lg -->
    <aside
      class="fixed left-0 top-0 h-full bg-tertiary flex flex-col pt-9 pb-6 z-40 transform transition-all duration-200 lg:translate-x-0"
      [class.translate-x-0]="sidebarAbierto()" [class.-translate-x-full]="!sidebarAbierto()"
      [class.w-64]="!colapsado()" [class.w-20]="colapsado()">
      <div class="greca absolute top-0 inset-x-0" aria-hidden="true"></div>
      <div class="px-5 mb-8 flex items-center justify-between gap-3">
        <div class="flex items-center gap-3 min-w-0">
          <img src="logo-funproeib.png" alt="Funproeib" class="h-11 w-11 bg-white rounded-lg p-1 object-contain shrink-0" />
          @if (!colapsado()) {
            <div class="min-w-0">
              <p class="text-white font-bold leading-tight truncate">FUNPROEIB ANDES</p>
              <p class="text-on-tertiary-container text-xs truncate">Panel Administrativo</p>
            </div>
          }
        </div>
        <button type="button" (click)="sidebarAbierto.set(false)" aria-label="Cerrar menú"
          class="lg:hidden shrink-0 text-on-tertiary-container hover:text-white">
          <span class="material-symbols-outlined">close</span>
        </button>
      </div>

      <nav class="barra-lateral flex-1 px-3 space-y-4 overflow-y-auto">
        @for (seccion of secciones; track seccion.titulo) {
          <div>
            @if (!colapsado()) {
              <p class="px-4 mb-1 text-[11px] font-bold text-on-tertiary-container/70">{{ seccion.titulo }}</p>
            }
            <div class="space-y-0.5">
              @for (item of seccion.items; track item.ruta) {
                <a [routerLink]="item.ruta" [class.bg-tertiary-container]="activo(item)" [class.text-white]="activo(item)" [class.text-on-tertiary-container]="!activo(item)"
                  [attr.aria-current]="activo(item) ? 'page' : null" (click)="sidebarAbierto.set(false)" [title]="colapsado() ? item.label : ''"
                  class="flex items-center gap-3 px-4 py-2 rounded-lg hover:bg-tertiary-container hover:text-white transition-colors" [class.justify-center]="colapsado()">
                  <span class="material-symbols-outlined shrink-0">{{ item.icono }}</span>
                  @if (!colapsado()) { <span class="font-medium text-sm flex-1">{{ item.label }}</span> }
                  @if (item.ruta === '/admin/configuracion' && pendientesIdentidad() > 0) {
                    @if (colapsado()) { <span class="absolute ml-7 -mt-5 w-2 h-2 rounded-full bg-error"></span> }
                    @else { <span class="px-2 py-0.5 etiqueta bg-error text-white" title="Cuentas por verificar">{{ pendientesIdentidad() }}</span> }
                  }
                </a>
              }
            </div>
          </div>
        }
      </nav>

      <div class="px-3 pt-4 border-t border-tertiary-container space-y-1">
        <button (click)="alternarColapsado()" [title]="colapsado() ? 'Expandir menú' : 'Colapsar menú'"
          class="hidden lg:flex w-full items-center justify-center py-2.5 rounded-xl text-on-tertiary-container hover:bg-tertiary-container hover:text-white transition-colors">
          <span class="material-symbols-outlined shrink-0">{{ colapsado() ? 'chevron_right' : 'chevron_left' }}</span>
        </button>
        <button (click)="salir()" [title]="colapsado() ? 'Cerrar sesión' : ''"
          class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-on-tertiary-container hover:bg-tertiary-container hover:text-white transition-colors"
          [class.justify-center]="colapsado()">
          <span class="material-symbols-outlined shrink-0">logout</span>
          @if (!colapsado()) { <span class="font-medium text-sm">Cerrar sesión</span> }
        </button>
      </div>
    </aside>

    <!-- Contenido -->
    <div [class]="'flex-1 flex flex-col min-h-screen w-full min-w-0 transition-all duration-200 ' + (colapsado() ? 'lg:ml-20' : 'lg:ml-64')">
      <header class="h-16 bg-white border-b border-outline-variant flex items-center justify-between lg:justify-end px-4 lg:px-6 gap-4 sticky top-0 z-20">
        <button type="button" (click)="sidebarAbierto.set(true)" aria-label="Abrir menú"
          class="lg:hidden text-on-surface-variant hover:text-primary">
          <span class="material-symbols-outlined">menu</span>
        </button>
        <a routerLink="/admin/perfil" title="Mi perfil" class="flex items-center gap-4 min-w-0 rounded-lg px-2 py-1 hover:bg-surface-low transition-colors">
          <div class="text-right hidden sm:block min-w-0">
            <p class="font-bold text-sm text-on-surface truncate">{{ auth.usuario()?.nombreCompleto }}</p>
            <p class="text-xs text-on-surface-variant">Administrador</p>
          </div>
          <div class="w-10 h-10 rounded-full bg-primary text-white flex items-center justify-center font-bold shrink-0">
            {{ inicial() }}
          </div>
        </a>
      </header>
      <main class="flex-1 p-4 lg:p-6 min-w-0"><router-outlet /></main>
    </div>
  </div>
  `,
})
export class AdminLayoutComponent implements OnInit, OnDestroy {
  readonly secciones: { titulo: string; items: ItemMenu[] }[] = [
    {
      titulo: 'Panel',
      items: [
        { ruta: '/admin', label: 'Inicio', icono: 'home' },
      ],
    },
    {
      titulo: 'Convocatorias',
      items: [
        { ruta: '/admin/programas', label: 'Programas', icono: 'school' },
        { ruta: '/admin/postulantes', label: 'Postulantes', icono: 'group', incluye: ['/admin/postulaciones', '/admin/expediente'] },
        { ruta: '/admin/documentos', label: 'Documentos', icono: 'folder_open' },
        { ruta: '/admin/beneficiarios', label: 'Beneficiarios', icono: 'workspace_premium' },
        { ruta: '/admin/evaluaciones', label: 'Evaluaciones', icono: 'assessment' },
      ],
    },
    {
      titulo: 'Administración',
      items: [
        { ruta: '/admin/configuracion', label: 'Configuración', icono: 'tune', incluye: ['/admin/usuarios', '/admin/correos', '/admin/lista-negra'] },
        { ruta: '/admin/reportes', label: 'Reportes', icono: 'summarize' },
      ],
    },
  ];

  pendientesIdentidad = signal(0);
  sidebarAbierto = signal(false);
  colapsado = signal(this.leerColapsado());
  private intervalId?: ReturnType<typeof setInterval>;

  constructor(public auth: AuthService, private router: Router, private usuarioService: UsuarioService) {}

  ngOnInit(): void {
    this.cargarPendientesIdentidad();
    // No hay notificaciones push: aproxima el "aviso" refrescando el contador cada 30s.
    this.intervalId = setInterval(() => this.cargarPendientesIdentidad(), 30000);
  }

  ngOnDestroy(): void {
    if (this.intervalId) clearInterval(this.intervalId);
  }

  private cargarPendientesIdentidad(): void {
    this.usuarioService.listarPendientesIdentidad().subscribe({
      next: (d) => this.pendientesIdentidad.set(d.length),
      error: () => {},
    });
  }

  /** Un ítem sigue marcado en las pantallas que se abren desde él, aunque su dirección sea otra. */
  activo(item: ItemMenu): boolean {
    const url = this.router.url.split('?')[0];
    if (item.ruta === '/admin') return url === '/admin';
    return [item.ruta, ...(item.incluye ?? [])].some(ruta => url === ruta || url.startsWith(ruta + '/'));
  }

  inicial(): string {
    return this.auth.usuario()?.nombreCompleto?.charAt(0)?.toUpperCase() ?? 'A';
  }

  // Comodidad visual por navegador, no un dato del usuario: se guarda en localStorage, nunca en el backend.
  private leerColapsado(): boolean {
    try { return localStorage.getItem('admin.sidebarColapsado') === 'true'; } catch { return false; }
  }

  alternarColapsado(): void {
    const nuevo = !this.colapsado();
    this.colapsado.set(nuevo);
    try { localStorage.setItem('admin.sidebarColapsado', String(nuevo)); } catch { /* ignorado */ }
  }

  salir(): void {
    this.auth.logout();
    this.router.navigate(['/']);
  }
}
