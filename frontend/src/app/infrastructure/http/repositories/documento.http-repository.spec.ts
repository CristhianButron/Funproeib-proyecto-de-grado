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
});
