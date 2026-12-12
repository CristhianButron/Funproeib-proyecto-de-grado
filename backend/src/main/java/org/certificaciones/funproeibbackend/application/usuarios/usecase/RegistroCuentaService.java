package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioRegistroRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;


public interface RegistroCuentaService {

    UsuarioResponse registrar(UsuarioRegistroRequest request, ArchivoSubido carnetAnverso, ArchivoSubido carnetReverso);

    void verificarCorreo(String token);

    void reenviarVerificacion(String correo);
}
