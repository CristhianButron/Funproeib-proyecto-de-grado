package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.usuarios.dto.AdminCambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordObligatorioRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.RestablecerPasswordRequest;


public interface ContrasenaService {

    void cambiarPassword(CambiarPasswordRequest request);

    void cambiarPasswordObligatorio(CambiarPasswordObligatorioRequest request);

    void cambiarPasswordAdmin(Long id, AdminCambiarPasswordRequest request);

    void solicitarRecuperacionPassword(String correo);

    void restablecerPassword(RestablecerPasswordRequest request);
}
