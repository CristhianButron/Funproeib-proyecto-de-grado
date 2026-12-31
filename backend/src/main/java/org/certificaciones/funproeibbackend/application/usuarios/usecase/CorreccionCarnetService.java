package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CorreccionPendienteResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.PedirCorreccionRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;

public interface CorreccionCarnetService {

    UsuarioResponse pedir(Long idUsuario, PedirCorreccionRequest request);

    CorreccionPendienteResponse consultar(String token);

    void entregar(String token, ArchivoSubido carnetAnverso, ArchivoSubido carnetReverso);
}
