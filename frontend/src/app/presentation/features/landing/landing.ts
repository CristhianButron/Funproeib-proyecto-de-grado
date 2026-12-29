import { Component, OnDestroy, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ProgramaService } from '../../../application/services/programa.service';
import { ReqDocumentoService } from '../../../application/services/reqdoc.service';
import { ProgramaResponse } from '../../../domain/models/programa.model';
import { ReqDocumentoResponse } from '../../../domain/models/documento.model';
import { FechaPipe, LegiblePipe } from '../../shared/pipes/texto.pipes';

@Component({
  selector: 'app-landing',
  imports: [FechaPipe, LegiblePipe, RouterLink],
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
          <a routerLink="/login" class="whitespace-nowrap px-2 sm:px-5 py-2 rounded-lg font-semibold text-primary hover:bg-surface-low transition-colors">
            Iniciar sesión
          </a>
          <a routerLink="/registro" class="px-5 py-2 rounded-lg font-semibold bg-primary text-white hover:bg-primary-dark transition-colors shadow-card">
            Registrarse
          </a>
        </div>
      </div>
    </header>

    <section class="bg-white">
      <div class="max-w-6xl mx-auto px-6 py-12 md:py-16 grid md:grid-cols-[1fr_22rem] gap-12 items-center">
        <div>
          <h1 class="text-4xl md:text-5xl font-semibold text-tinta leading-tight">
            Postula a los programas de formación de FUNPROEIB ANDES
          </h1>
          <p class="mt-5 text-on-surface-variant text-xl leading-relaxed max-w-prose">
            Diplomados, cursos y talleres. Todo el trámite se hace aquí, desde la postulación hasta el resultado.
          </p>
          <div class="mt-8 flex flex-wrap gap-3">
            <a routerLink="/registro" class="px-6 py-3 rounded-lg font-semibold bg-primary text-white hover:bg-primary-dark transition-colors">Quiero postular</a>
            <a href="#programas" class="px-6 py-3 rounded-lg font-semibold border border-primary text-primary hover:bg-primary-fixed transition-colors">Ver programas abiertos</a>
          </div>
        </div>
        <!-- Encuadre izquierdo: deja fuera el texto que trae la foto. -->
        <img src="carrusel-1.webp" alt="" class="hidden md:block w-full h-[26rem] object-cover object-left rounded-xl" />
      </div>
      <div class="greca" aria-hidden="true"></div>
    </section>

    <!-- Galería de fotos de la fundación -->
    <section class="relative overflow-hidden h-[28rem] md:h-[42rem] bg-tertiary">
      @for (s of slides; track s.imagen + $index; let i = $index) {
        <img [src]="s.imagen" alt="" class="absolute inset-0 w-full h-full object-cover transition-opacity duration-700"
          [class.opacity-100]="slideActual() === i" [class.opacity-0]="slideActual() !== i"
          [class.pointer-events-none]="slideActual() !== i" />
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
        @for (s of slides; track s.imagen + $index; let i = $index) {
          <button type="button" (click)="irASlide(i)" [attr.aria-label]="'Ir a la imagen ' + (i + 1)"
            class="h-2 rounded-full transition-all"
            [class.w-6]="slideActual() === i" [class.bg-white]="slideActual() === i"
            [class.w-2]="slideActual() !== i" [class.bg-white/50]="slideActual() !== i">
          </button>
        }
      </div>
    </section>

    <section class="max-w-6xl mx-auto px-6 py-14">
      <h2 class="text-3xl font-semibold text-tinta mb-8">Cómo postular</h2>
      <ol class="grid sm:grid-cols-2 lg:grid-cols-4 gap-x-8 gap-y-8">
        @for (p of pasos; track p.titulo; let i = $index) {
          <li class="border-t-2 border-tinta pt-4">
            <p class="font-titulo text-2xl text-tinta">{{ i + 1 }}</p>
            <h3 class="mt-1 font-semibold text-lg">{{ p.titulo }}</h3>
            <p class="mt-1 text-on-surface-variant leading-relaxed">{{ p.texto }}</p>
          </li>
        }
      </ol>
    </section>

    <!-- Programas -->
    <section id="programas" class="bg-white border-y border-outline-variant">
      <div class="max-w-6xl mx-auto px-6 py-14">
        <div class="mb-8">
          <h2 class="text-3xl font-semibold text-tinta">Programas disponibles</h2>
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
              <a [routerLink]="['/programas', p.id]" class="group rounded-2xl border border-outline-variant overflow-hidden shadow-card hover:border-primary transition-colors bg-white flex flex-col">
                <div class="p-6 flex-1 flex flex-col">
                  <span class="inline-flex items-center gap-1 text-xs font-bold text-secondary">
                    <span class="material-symbols-outlined text-[16px] group-hover:scale-110 transition-transform">{{ iconoTipo(p.tipo) }}</span> {{ p.tipo | legible }}
                  </span>
                  <h3 class="font-bold text-on-surface text-lg mt-1 group-hover:text-primary transition-colors">{{ p.nombre }}</h3>
                  <div class="mt-4 space-y-3 text-sm text-on-surface-variant flex-1">
                    <p class="flex items-center gap-2">
                      <span class="material-symbols-outlined text-[18px] text-primary">event</span>
                      {{ p.fechaInicio | fecha }} → {{ p.fechaFin | fecha }}
                    </p>
                    @if (requisitosPorPrograma()[p.id]?.length) {
                      <div>
                        <p class="text-xs font-bold text-on-surface-variant mb-1">Requisitos</p>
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
        <div class="mb-8">
          <h2 class="text-3xl font-semibold text-tinta">¿Tienes dudas?</h2>
          <p class="text-on-surface-variant mt-2">Escríbenos o llámanos, el equipo organizador te puede ayudar.</p>
        </div>
        <div class="grid sm:grid-cols-2 lg:grid-cols-4 gap-8">
          @for (c of contacto; track c.titulo) {
            <div>
              <h3 class="font-semibold">{{ c.titulo }}</h3>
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

  pasos = [
    { titulo: 'Crea tu cuenta', texto: 'Con tus datos y una foto de tu carnet. La fundación verifica tu identidad.' },
    { titulo: 'Elige un programa', texto: 'Lee la convocatoria, revisa qué se pide y postula.' },
    { titulo: 'Completa los pasos', texto: 'Sube los documentos y responde las preguntas. Puedes seguir otro día.' },
    { titulo: 'Recibe el resultado', texto: 'El equipo evalúa a todos con los mismos criterios y te avisa por correo.' },
  ];

  slides = [
    { imagen: 'carrusel-2.webp' },
    { imagen: 'carrusel-3.webp' },
    { imagen: 'carrusel-1.webp' },
  ];
  slideActual = signal(0);
  private intervaloCarrusel?: ReturnType<typeof setInterval>;

  contacto: { titulo: string; lineas: { texto: string; href?: string }[] }[] = [
    { titulo: 'FUNPROEIB ANDES', lineas: [
      { texto: 'Fundación para la Educación en Contextos de Multilingüismo y Pluriculturalidad.' },
    ] },
    { titulo: 'Dirección', lineas: [
      { texto: 'Calle Néstor Morales N° 947' },
      { texto: '(entre Av. Aniceto Arce y Av. Ramón Rivero – Zona Muyurina)' },
      { texto: 'Edificio Jade 2° piso' },
    ] },
    { titulo: 'Correo electrónico', lineas: [
      { texto: 'fundacion@funproeibandes.org', href: 'mailto:fundacion@funproeibandes.org' },
    ] },
    { titulo: 'Teléfonos', lineas: [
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
