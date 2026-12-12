package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.usuarios.dto.LoginRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;


public interface AutenticacionService {

    UsuarioResponse login(LoginRequest request);
}
