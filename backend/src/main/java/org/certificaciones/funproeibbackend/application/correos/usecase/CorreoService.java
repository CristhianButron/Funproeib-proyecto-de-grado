package org.certificaciones.funproeibbackend.application.correos.usecase;

import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.correos.dto.CorreoResponse;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;

import java.util.Map;

public interface CorreoService {

    PageResponse<CorreoResponse> listar(EstadoCorreo estado, int pagina, int tamano);

    /** Cantidad de correos en cada estado. */
    Map<EstadoCorreo, Long> resumen();

    CorreoResponse reintentar(Long id);
}
