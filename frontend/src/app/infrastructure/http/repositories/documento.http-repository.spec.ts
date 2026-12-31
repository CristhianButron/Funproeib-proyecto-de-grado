import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { DocumentoHttpRepository } from './documento.http-repository';

describe('DocumentoHttpRepository', () => {
  it('manda el motivo en el cuerpo, no en la dirección', () => {
    TestBed.configureTestingModule({ providers: [DocumentoHttpRepository, provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);

    TestBed.inject(DocumentoHttpRepository).observar(7, 'Falta el sello').subscribe();

    const pedido = http.expectOne(r => r.method === 'PATCH' && r.url.endsWith('/documentos/7/observar'));
    expect(pedido.request.urlWithParams).not.toContain('?');
    expect(pedido.request.body).toEqual({ motivo: 'Falta el sello' });
    http.verify();
  });

  it('la búsqueda solo manda los filtros elegidos, y el archivo dice si se consulta o se descarga', () => {
    TestBed.configureTestingModule({ providers: [DocumentoHttpRepository, provideHttpClient(), provideHttpClientTesting()] });
    const http = TestBed.inject(HttpTestingController);
    const repositorio = TestBed.inject(DocumentoHttpRepository);

    repositorio.buscar({ texto: 'título & más', categoria: undefined, fechaDesde: '' }, 2, 20).subscribe();
    const pedido = http.expectOne(r => r.url.includes('/documentos/buscar'));
    const query = new URL(pedido.request.urlWithParams, 'http://x').searchParams;
    expect(Object.fromEntries(query)).toEqual({ pagina: '2', tamano: '20', texto: 'título & más' });

    repositorio.obtenerArchivo(7, 'DESCARGA').subscribe();
    http.expectOne(r => r.url.endsWith('/documentos/7/archivo?accion=DESCARGA'));
    repositorio.obtenerArchivo(7, 'CONSULTA', 1).subscribe();
    http.expectOne(r => r.url.endsWith('/documentos/7/versiones/1/archivo?accion=CONSULTA'));
    http.verify();
  });
});
