import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ProgramaService } from '../../core/services/programa.service';
import { ReqDocumentoService } from '../../core/services/reqdoc.service';
import { ProgramaResponse } from '../../core/models/programa.model';
import { ReqDocumentoResponse } from '../../core/models/documento.model';

@Component({
  selector: 'app-landing',
  imports: [RouterLink],
  template: `
  <div class="min-h-screen flex flex-col bg-surface">
    <!-- Header -->
    <header class="sticky top-0 z-40 bg-white/90 backdrop-blur border-b border-outline-variant">
      <div class="max-w-6xl mx-auto px-6 h-20 flex items-center justify-between">
        <div class="flex items-center gap-3">
          <img src="logo-funproeib.png" alt="FUNPROEIB ANDES" class="h-14 w-auto object-contain" />
          <div class="hidden sm:block">
            <p class="font-extrabold text-primary-dark leading-tight text-lg">FUNPROEIB ANDES</p>
            <p class="text-xs text-on-surface-variant">Sistema de Gestión Académica y de Postulaciones</p>
          </div>
        </div>
        <div class="flex items-center gap-3">
          <a routerLink="/login" class="px-5 py-2 rounded-lg font-semibold text-primary hover:bg-surface-low transition-colors">
            Iniciar sesión
          </a>
          <a routerLink="/registro" class="px-5 py-2 rounded-lg font-semibold bg-primary text-white hover:bg-primary-dark transition-colors shadow-card">
            Registrarse
          </a>
        </div>
      </div>
    </header>

    <!-- Hero -->
    <section class="bg-gradient-to-b from-white to-surface">
      <div class="max-w-6xl mx-auto px-6 py-16 grid md:grid-cols-2 gap-10 items-center">
        <div>
          <span class="inline-block px-3 py-1 rounded-full bg-secondary-light text-on-secondary-container text-xs font-bold mb-4">
            Sistema de Postulación y Selección para Programas de Formación
          </span>
          <h1 class="text-4xl md:text-5xl font-extrabold text-primary-dark leading-tight tracking-tight">
            Postula a los programas de formación de FUNPROEIB ANDES
          </h1>
          <p class="mt-5 text-on-surface-variant text-lg leading-relaxed">
            Plataforma de registro de postulaciones y selección de participantes
            para programas de formación.
          </p>
          <div class="mt-8 flex flex-wrap gap-4">
            <a routerLink="/registro" class="px-7 py-3 rounded-xl font-bold bg-primary text-white hover:bg-primary-dark transition-all shadow-card flex items-center gap-2">
              <span class="material-symbols-outlined">how_to_reg</span>
              Quiero postularme
            </a>
            <a href="#programas" class="px-7 py-3 rounded-xl font-bold border-2 border-primary text-primary hover:bg-primary hover:text-white transition-all flex items-center gap-2">
              <span class="material-symbols-outlined">school</span>
              Ver programas
            </a>
          </div>
        </div>
        <div class="flex justify-center">
          <div class="bg-white rounded-3xl shadow-card-hover p-10 border border-outline-variant">
            <img src="logo-funproeib.png" alt="FUNPROEIB ANDES" class="h-64 w-auto object-contain" />
          </div>
        </div>
      </div>
    </section>

    <!-- Galería: imágenes de relleno hasta cargar fotos reales de la fundación (ver ngOnDestroy/slides) -->
    <section class="relative overflow-hidden h-72 md:h-96">
      @for (s of slides; track s.titulo; let i = $index) {
        <div class="absolute inset-0 transition-opacity duration-700 bg-gradient-to-br flex items-center justify-center text-center px-6"
          [class]="s.gradiente"
          [class.opacity-100]="slideActual() === i" [class.opacity-0]="slideActual() !== i"
          [class.pointer-events-none]="slideActual() !== i">
          <div class="text-white max-w-xl">
            <div class="mx-auto w-20 h-20 md:w-24 md:h-24 rounded-2xl bg-white shadow-lg flex items-center justify-center p-2">
              <img [src]="s.imagen" alt="FUNPROEIB ANDES" class="w-full h-full object-contain" />
            </div>
            <h3 class="mt-4 text-2xl md:text-3xl font-extrabold">{{ s.titulo }}</h3>
            <p class="mt-2 text-sm md:text-base text-white/85">{{ s.descripcion }}</p>
          </div>
        </div>
      }

      <button type="button" (click)="slideAnterior()" aria-label="Imagen anterior"
        class="absolute left-3 top-1/2 -translate-y-1/2 w-10 h-10 rounded-full bg-black/25 hover:bg-black/40 text-white flex items-center justify-center transition-colors">
        <span class="material-symbols-outlined">chevron_left</span>
      </button>
      <button type="button" (click)="slideSiguiente()" aria-label="Siguiente imagen"
        class="absolute right-3 top-1/2 -translate-y-1/2 w-10 h-10 rounded-full bg-black/25 hover:bg-black/40 text-white flex items-center justify-center transition-colors">
        <span class="material-symbols-outlined">chevron_right</span>
      </button>

      <div class="absolute bottom-4 left-1/2 -translate-x-1/2 flex gap-2">
        @for (s of slides; track s.titulo; let i = $index) {
          <button type="button" (click)="irASlide(i)" [attr.aria-label]="'Ir a la imagen ' + (i + 1)"
            class="h-2 rounded-full transition-all"
            [class.w-6]="slideActual() === i" [class.bg-white]="slideActual() === i"
            [class.w-2]="slideActual() !== i" [class.bg-white/50]="slideActual() !== i">
          </button>
        }
      </div>
    </section>

    <!-- Características -->
    <section class="max-w-6xl mx-auto px-6 py-12 grid sm:grid-cols-3 gap-6">
      @for (f of caracteristicas; track f.titulo) {
        <div class="bg-white rounded-2xl p-6 border border-outline-variant shadow-card">
          <div class="w-12 h-12 rounded-xl bg-primary-fixed text-primary flex items-center justify-center mb-4">
            <span class="material-symbols-outlined">{{ f.icono }}</span>
          </div>
          <h3 class="font-bold text-on-surface text-lg">{{ f.titulo }}</h3>
          <p class="text-on-surface-variant text-sm mt-2 leading-relaxed">{{ f.texto }}</p>
        </div>
      }
    </section>

    <!-- Programas -->
    <section id="programas" class="bg-white border-y border-outline-variant">
      <div class="max-w-6xl mx-auto px-6 py-14">
        <div class="text-center mb-10">
          <h2 class="text-3xl font-extrabold text-primary-dark">Programas disponibles</h2>
          <p class="text-on-surface-variant mt-2">Convocatorias abiertas para postulación</p>
        </div>

        @if (cargando()) {
          <p class="text-center text-on-surface-variant py-10">Cargando programas...</p>
        } @else if (programasAbiertos().length === 0) {
          <div class="text-center py-12 text-on-surface-variant">
            <span class="material-symbols-outlined text-5xl text-outline-variant">inbox</span>
            <p class="mt-3">No hay convocatorias abiertas en este momento.</p>
          </div>
        } @else {
          <div class="grid md:grid-cols-3 gap-6">
            @for (p of programasAbiertos(); track p.id) {
              <a [routerLink]="['/programas', p.id]" class="group rounded-2xl border border-outline-variant overflow-hidden shadow-card hover:shadow-card-hover hover:border-primary/40 hover:-translate-y-1 transition-all duration-300 bg-white flex flex-col">
                <div class="h-2 group-hover:h-3 bg-gradient-to-r from-primary to-secondary transition-all duration-300"></div>
                <div class="p-6 flex-1 flex flex-col">
                  <span class="inline-flex items-center gap-1 text-xs font-bold text-secondary uppercase">
                    <span class="material-symbols-outlined text-[16px] group-hover:scale-110 transition-transform">{{ iconoTipo(p.tipo) }}</span> {{ p.tipo }}
                  </span>
                  <h3 class="font-bold text-on-surface text-lg mt-1 group-hover:text-primary transition-colors">{{ p.nombre }}</h3>
                  <div class="mt-4 space-y-3 text-sm text-on-surface-variant flex-1">
                    <p class="flex items-center gap-2">
                      <span class="material-symbols-outlined text-[18px] text-primary">event</span>
                      {{ p.fechaInicio }} → {{ p.fechaFin }}
                    </p>
                    @if (requisitosPorPrograma()[p.id]?.length) {
                      <div>
                        <p class="text-xs font-bold text-on-surface-variant uppercase mb-1">Requisitos</p>
                        <ul class="space-y-1">
                          @for (r of requisitosPorPrograma()[p.id].slice(0, 3); track r.id) {
                            <li class="flex items-start gap-1.5"><span class="material-symbols-outlined text-[14px] text-secondary mt-0.5">check_circle</span>{{ r.nombreDocumento }}</li>
                          }
                        </ul>
                      </div>
                    }
                  </div>
                  <p class="mt-5 text-sm font-bold text-primary flex items-center gap-1">
                    Ver convocatoria completa <span class="material-symbols-outlined text-[16px] group-hover:translate-x-0.5 transition-transform">arrow_forward</span>
                  </p>
                </div>
              </a>
            }
          </div>
        }
      </div>
    </section>

    <!-- Contacto -->
    <section class="bg-surface">
      <div class="max-w-6xl mx-auto px-6 py-14">
        <div class="text-center mb-10">
          <h2 class="text-3xl font-extrabold text-primary-dark">¿Tienes dudas?</h2>
          <p class="text-on-surface-variant mt-2">Escríbenos o llámanos, el equipo organizador te puede ayudar.</p>
        </div>
        <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-6 max-w-5xl mx-auto">
          @for (c of contacto; track c.titulo) {
            <div class="bg-white rounded-2xl p-6 border border-outline-variant shadow-card text-center">
              <div class="w-12 h-12 mx-auto rounded-xl bg-primary-fixed text-primary flex items-center justify-center mb-4">
                <span class="material-symbols-outlined">{{ c.icono }}</span>
              </div>
              <h3 class="font-bold text-on-surface">{{ c.titulo }}</h3>
              @for (l of c.lineas; track l.texto) {
                @if (l.href) {
                  <p class="text-sm mt-1"><a [href]="l.href" class="text-primary hover:underline">{{ l.texto }}</a></p>
                } @else {
                  <p class="text-on-surface-variant text-sm mt-1">{{ l.texto }}</p>
                }
              }
            </div>
          }
        </div>
      </div>
    </section>

    <!-- CTA Footer -->
    <footer class="bg-tertiary text-white mt-auto">
      <div class="max-w-6xl mx-auto px-6 py-10 flex flex-col md:flex-row items-center justify-between gap-6">
        <div class="flex items-center gap-3">
          <img src="logo-funproeib.png" alt="Funproeib" class="h-12 w-auto bg-white rounded-lg p-1" />
          <div>
            <p class="font-bold">FUNPROEIB ANDES</p>
            <p class="text-on-tertiary-container text-sm">Sistema de Gestión Académica y de Postulaciones</p>
          </div>
        </div>
        <p class="text-on-tertiary-container text-sm text-center">
          © 2026 Fundación FUNPROEIB ANDES · Cochabamba, Bolivia
        </p>
      </div>
    </footer>
  </div>
  `,
})
export class LandingComponent implements OnInit, OnDestroy {
  programas = signal<ProgramaResponse[]>([]);
  cargando = signal(true);

  caracteristicas = [
    { icono: 'verified', titulo: 'Postulación en línea', texto: 'Regístrate y postula a las convocatorias abiertas sin trámites en papel.' },
    { icono: 'fact_check', titulo: 'Verificación de requisitos', texto: 'Carga tus documentos y el sistema valida automáticamente los requisitos.' },
    { icono: 'workspace_premium', titulo: 'Evaluación transparente', texto: 'Tu postulación es evaluada con criterios estandarizados y públicos.' },
  ];

  // Relleno hasta tener fotos reales de la fundación: reemplazar "gradiente"
  // por una imagen de fondo (ver plantilla) cuando se carguen.
  // "imagen" usa el logo en los 4 slides como relleno; cuando lleguen las
  // fotos reales de la fundación, basta con cambiar esta ruta por cada una.
  slides = [
    { imagen: 'logo-funproeib.png', titulo: 'Educación en contextos de multilingüismo', descripcion: 'Formación con pertinencia para comunidades lingüística y culturalmente diversas.', gradiente: 'from-primary to-primary-dark' },
    { imagen: 'logo-funproeib.png', titulo: 'Pertinencia intercultural', descripcion: 'Programas pensados desde y para la pluriculturalidad.', gradiente: 'from-secondary to-on-secondary-container' },
    { imagen: 'logo-funproeib.png', titulo: 'Programas para profesionales de la educación', descripcion: 'Diplomados, cursos y talleres de formación continua.', gradiente: 'from-tertiary to-tertiary-container' },
    { imagen: 'logo-funproeib.png', titulo: 'Construyendo pluriculturalidad desde la formación', descripcion: 'Un espacio de encuentro para docentes y comunidades educativas.', gradiente: 'from-primary-dark to-secondary' },
  ];
  slideActual = signal(0);
  private intervaloCarrusel?: ReturnType<typeof setInterval>;

  contacto: { icono: string; titulo: string; lineas: { texto: string; href?: string }[] }[] = [
    { icono: 'account_balance', titulo: 'FUNPROEIB ANDES', lineas: [
      { texto: 'Fundación para la Educación en Contextos de Multilingüismo y Pluriculturalidad.' },
    ] },
    { icono: 'location_on', titulo: 'Dirección', lineas: [
      { texto: 'Calle Néstor Morales N° 947' },
      { texto: '(entre Av. Aniceto Arce y Av. Ramón Rivero – Zona Muyurina)' },
      { texto: 'Edificio Jade 2° piso' },
    ] },
    { icono: 'mail', titulo: 'Correo electrónico', lineas: [
      { texto: 'fundacion@funproeibandes.org', href: 'mailto:fundacion@funproeibandes.org' },
    ] },
    { icono: 'call', titulo: 'Teléfonos', lineas: [
      { texto: '(591-4) 4530037', href: 'tel:+59144530037' },
      { texto: '(591) 77940510', href: 'tel:+59177940510' },
    ] },
  ];

  programasAbiertos = signal<ProgramaResponse[]>([]);
  requisitosPorPrograma = signal<Record<number, ReqDocumentoResponse[]>>({});

  constructor(private programaService: ProgramaService, private reqDocService: ReqDocumentoService) {}

  iconoTipo(tipo: string): string {
    const map: Record<string, string> = { DIPLOMADO: 'school', CURSO: 'menu_book', TALLER: 'construction' };
    return map[tipo] ?? 'school';
  }

  ngOnInit(): void {
    this.programaService.listarTodos().subscribe({
      next: (data) => {
        this.programas.set(data);
        const abiertos = data.filter(p => p.estado === 'ABIERTO');
        this.programasAbiertos.set(abiertos);
        this.cargando.set(false);

        if (abiertos.length > 0) {
          forkJoin(abiertos.map(p => this.reqDocService.listarPorPrograma(p.id).pipe(catchError(() => of([]))))).subscribe((listas) => {
            const mapa: Record<number, ReqDocumentoResponse[]> = {};
            abiertos.forEach((p, i) => mapa[p.id] = listas[i]);
            this.requisitosPorPrograma.set(mapa);
          });
        }
      },
      error: () => this.cargando.set(false),
    });

    this.intervaloCarrusel = setInterval(() => this.slideSiguiente(), 6000);
  }

  ngOnDestroy(): void {
    clearInterval(this.intervaloCarrusel);
  }

  slideSiguiente(): void {
    this.slideActual.update(i => (i + 1) % this.slides.length);
  }

  slideAnterior(): void {
    this.slideActual.update(i => (i - 1 + this.slides.length) % this.slides.length);
  }

  irASlide(i: number): void {
    this.slideActual.set(i);
  }
}
