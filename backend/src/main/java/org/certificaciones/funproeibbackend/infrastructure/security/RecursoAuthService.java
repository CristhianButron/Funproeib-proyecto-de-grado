package org.certificaciones.funproeibbackend.infrastructure.security;

import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Verifica que quien pide un recurso anidado a una postulación (documentos, respuestas) sea su dueño; si no existe, deniega en vez de lanzar.
@Component("recursoAuth")
@RequiredArgsConstructor
public class RecursoAuthService {

    private final PostulacionRepository postulacionRepository;
    private final DocumentoRepository documentoRepository;
    private final RespuestaPostulacionRepository respuestaRepository;

    // @Transactional porque usuario/postulacion son LAZY: sin sesión abierta durante el .map(), lanzaría LazyInitializationException.
    @Transactional(readOnly = true)
    public boolean esDuenoDePostulacion(Long idPostulacion, String idUsuarioAutenticado) {
        if (idPostulacion == null || idUsuarioAutenticado == null) {
            return false;
        }
        return postulacionRepository.findById(idPostulacion)
                .map(p -> idUsuarioAutenticado.equals(p.getUsuario().getId().toString()))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean esDuenoDeDocumento(Long idDocumento, String idUsuarioAutenticado) {
        if (idDocumento == null || idUsuarioAutenticado == null) {
            return false;
        }
        return documentoRepository.findById(idDocumento)
                .map(d -> idUsuarioAutenticado.equals(d.getPostulacion().getUsuario().getId().toString()))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean esDuenoDeRespuesta(Long idRespuesta, String idUsuarioAutenticado) {
        if (idRespuesta == null || idUsuarioAutenticado == null) {
            return false;
        }
        return respuestaRepository.findById(idRespuesta)
                .map(r -> idUsuarioAutenticado.equals(r.getPostulacion().getUsuario().getId().toString()))
                .orElse(false);
    }
}
