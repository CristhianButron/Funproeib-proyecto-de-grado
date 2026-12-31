package org.certificaciones.funproeibbackend.application.usuarios.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.AccesoDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.AvanceModuloRepository;
import org.certificaciones.funproeibbackend.domain.repository.CorreoSalienteRepository;
import org.certificaciones.funproeibbackend.domain.repository.DetalleEvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.EvaluacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.RespuestaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Elimina una cuenta con todo lo que cuelga de ella, incluidos sus archivos: no deben quedar carnets ni documentos sueltos.
@Service
@RequiredArgsConstructor
public class BajaDeCuentaService {

    private static final String ERROR_BORRADO = "No se pudo borrar un archivo de la cuenta eliminada";

    private final UsuarioRepository usuarioRepository;
    private final PostulacionRepository postulacionRepository;
    private final HistorialEstadoPostulacionRepository historialRepository;
    private final AvanceModuloRepository avanceModuloRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final DetalleEvaluacionRepository detalleEvaluacionRepository;
    private final RespuestaPostulacionRepository respuestaRepository;
    private final DocumentoRepository documentoRepository;
    private final AccesoDocumentoRepository accesoDocumentoRepository;
    private final CorreoSalienteRepository correoRepository;
    private final LecturaCarnetRepository lecturaCarnetRepository;
    private final AlmacenamientoArchivos almacenamiento;

    @Transactional
    public void eliminarConSusDatos(Usuario usuario) {
        List<Postulacion> postulaciones = postulacionRepository.findByUsuarioId(usuario.getId());
        postulaciones.forEach(p -> eliminarContenido(p.getId()));
        postulacionRepository.deleteAll(postulaciones);
        // Lo que consultó un administrador o evaluador se conserva: es el registro de quién vio documentos de otras personas.
        if (usuario.getRol() == RolUsuario.POSTULANTE) {
            accesoDocumentoRepository.deleteByIdUsuario(usuario.getId());
        }
        correoRepository.deleteByDestinatario(usuario.getCorreo());
        lecturaCarnetRepository.deleteByIdUsuario(usuario.getId());

        eliminarArchivo(usuario.getRutaCarnetAnverso());
        eliminarArchivo(usuario.getRutaCarnetReverso());
        usuarioRepository.delete(usuario);
    }

    private void eliminarContenido(Long idPostulacion) {
        evaluacionRepository.findByPostulacionId(idPostulacion).ifPresent(evaluacion -> {
            detalleEvaluacionRepository.deleteAll(detalleEvaluacionRepository.findByEvaluacionId(evaluacion.getId()));
            evaluacionRepository.delete(evaluacion);
        });
        avanceModuloRepository.deleteAll(avanceModuloRepository.findByPostulacionId(idPostulacion));
        historialRepository.deleteAll(historialRepository.findByPostulacionIdOrderByIdAsc(idPostulacion));
        respuestaRepository.deleteAll(respuestaRepository.findByPostulacionId(idPostulacion));

        List<Documento> documentos = documentoRepository.findByPostulacionId(idPostulacion);
        // Todas las versiones, no solo la actual.
        documentos.forEach(d -> d.rutasDeArchivos().forEach(this::eliminarArchivo));
        accesoDocumentoRepository.deleteByIdDocumentoIn(documentos.stream().map(Documento::getId).toList());
        documentoRepository.deleteAll(documentos);
    }

    private void eliminarArchivo(String ruta) {
        if (ruta != null) {
            almacenamiento.eliminar(ruta, ERROR_BORRADO);
        }
    }
}
