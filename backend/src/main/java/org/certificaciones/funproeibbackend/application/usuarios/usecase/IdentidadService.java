package org.certificaciones.funproeibbackend.application.usuarios.usecase;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import java.util.List;

public interface IdentidadService {

    ArchivoDescargable obtenerCarnet(Long id, boolean anverso);

    List<UsuarioResponse> listarPendientesIdentidad();

    UsuarioResponse verificarIdentidad(Long id);

    void rechazarIdentidad(Long id);
}
