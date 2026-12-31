package org.certificaciones.funproeibbackend.application.postulaciones.usecase;

import org.certificaciones.funproeibbackend.application.postulaciones.dto.AvanceModuloRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.MiProgramaResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.ParticipacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.SeguimientoResponse;

import java.util.List;

public interface SeguimientoService {

    SeguimientoResponse obtener(Long idPostulacion);

    /** Devuelve el seguimiento completo ya actualizado. */
    SeguimientoResponse registrar(Long idPostulacion, Long idModulo, AvanceModuloRequest request);

    /** Beneficiarios de un programa. */
    List<ParticipacionResponse> listarPorPrograma(Long idPrograma);

    /** Todos los programas en los que la persona fue aceptada, del más reciente al más antiguo. */
    List<ParticipacionResponse> listarPorUsuario(Long idUsuario);

    /** Los de quien hace la petición, del más reciente al más antiguo. */
    List<MiProgramaResponse> listarMios();
}
