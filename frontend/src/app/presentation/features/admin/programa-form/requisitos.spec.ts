import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ProgramaRequisitosComponent } from './requisitos';
import { ReqDocumentoService } from '../../../../application/services/reqdoc.service';
import { ConfirmDialogService } from '../../../shared/services/confirm-dialog.service';
import { ToastService } from '../../../shared/services/toast.service';
import { ReqDocumentoResponse } from '../../../../domain/models/documento.model';

function requisito(id: number, nombreDocumento: string): ReqDocumentoResponse {
  return { id, idPrograma: 9, nombrePrograma: 'Diplomado EIB', nombreDocumento, descripcion: '', obligatorio: true, tipoPermitido: 'PDF', categoria: null };
}

describe('ProgramaRequisitos - CRUD de requisitos de documentos', () => {
  let component: ProgramaRequisitosComponent;
  let toast: ToastService;
  let reqDocServiceFake: any;
  const confirmDialogFake = { confirmar: vi.fn() };

  beforeEach(() => {
    reqDocServiceFake = {
      listarPorPrograma: vi.fn(() => of([])),
      crear: vi.fn(),
      actualizar: vi.fn(),
      eliminar: vi.fn(),
    };
    toast = new ToastService();
    TestBed.configureTestingModule({
      providers: [
        { provide: ReqDocumentoService, useValue: reqDocServiceFake },
        { provide: ConfirmDialogService, useValue: confirmDialogFake },
        { provide: ToastService, useValue: toast },
      ],
    });
    const fixture = TestBed.createComponent(ProgramaRequisitosComponent);
    fixture.componentRef.setInput('idPrograma', 9);
    component = fixture.componentInstance;
    fixture.detectChanges();
    component.requisitos.set([requisito(1, 'Hoja de vida'), requisito(2, 'Carta de motivación')]);
  });

  it('iniciarEdicionReq precarga el formulario y cancelarEdicionReq lo cierra', () => {
    const r = component.requisitos()[0];
    component.iniciarEdicionReq(r);
    expect(component.editandoReqId()).toBe(r.id);
    expect(component.edicionReq.nombreDocumento).toBe(r.nombreDocumento);
    component.cancelarEdicionReq();
    expect(component.editandoReqId()).toBeNull();
  });

  it('guardarEdicionReq actualiza el requisito en la lista', () => {
    const r = component.requisitos()[0];
    const actualizado = { ...r, nombreDocumento: 'Cédula de identidad' };
    reqDocServiceFake.actualizar.mockReturnValue(of(actualizado));
    component.iniciarEdicionReq(r);
    component.edicionReq.nombreDocumento = 'Cédula de identidad';
    component.guardarEdicionReq(r);
    expect(reqDocServiceFake.actualizar).toHaveBeenCalledWith(r.id, { idPrograma: r.idPrograma, ...component.edicionReq });
    expect(component.requisitos().find(x => x.id === r.id)?.nombreDocumento).toBe('Cédula de identidad');
    expect(component.editandoReqId()).toBeNull();
  });

  it('eliminarReq quita el requisito de la lista si se confirma', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(true);
    reqDocServiceFake.eliminar.mockReturnValue(of(undefined));
    const r = component.requisitos()[0];

    await component.eliminarReq(r);

    expect(reqDocServiceFake.eliminar).toHaveBeenCalledWith(r.id);
    expect(component.requisitos().find(x => x.id === r.id)).toBeUndefined();
  });

  it('eliminarReq no hace nada si no se confirma', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(false);
    const r = component.requisitos()[0];

    await component.eliminarReq(r);

    expect(reqDocServiceFake.eliminar).not.toHaveBeenCalled();
  });

  it('eliminarReq muestra el error del backend sin modificar la lista si ya tiene documentos subidos', async () => {
    confirmDialogFake.confirmar.mockResolvedValue(true);
    reqDocServiceFake.eliminar.mockReturnValue(throwError(() => ({ mensaje: 'No se puede eliminar: ya hay postulantes que subieron este documento. Puedes editarlo en su lugar.' })));
    const r = component.requisitos()[0];

    await component.eliminarReq(r);

    expect(toast.mensaje()).toBe('No se puede eliminar: ya hay postulantes que subieron este documento. Puedes editarlo en su lugar.');
    expect(component.requisitos().find(x => x.id === r.id)).toBeDefined();
  });
});
