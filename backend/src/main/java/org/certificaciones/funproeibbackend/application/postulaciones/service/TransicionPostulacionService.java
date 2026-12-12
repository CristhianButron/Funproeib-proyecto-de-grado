package org.certificaciones.funproeibbackend.application.postulaciones.service;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.domain.model.HistorialEstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.repository.HistorialEstadoPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Único camino para guardar un cambio de estado: la regla la pone Postulacion y aquí queda registrado quién, cuándo y por qué.
@Service
@RequiredArgsConstructor
public class TransicionPostulacionService {

    private final PostulacionRepository postulacionRepository;
    private final HistorialEstadoPostulacionRepository historialRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioActual usuarioActual;

    @Transactional
    public Postulacion registrarCreacion(Postulacion nueva) {
        Postulacion guardada = postulacionRepository.save(nueva);
        registrar(guardada, null, "Postulación creada");
        return guardada;
    }

    @Transactional
    public Postulacion aplicar(Postulacion postulacion, EstadoPostulacion nuevo, String motivo) {
        EstadoPostulacion anterior = postulacion.getEstado();
        postulacion.cambiarEstado(nuevo);
        postulacionRepository.save(postulacion);
        registrar(postulacion, anterior, motivo);
        return postulacion;
    }

    private void registrar(Postulacion postulacion, EstadoPostulacion anterior, String motivo) {
        Long idUsuario = usuarioActual.id().orElse(null);
        historialRepository.save(HistorialEstadoPostulacion.builder()
                .postulacion(postulacion)
                .estadoAnterior(anterior == null ? null : anterior.name())
                .estadoNuevo(postulacion.getEstado().name())
                .idUsuario(idUsuario)
                .nombreUsuario(idUsuario == null ? null
                        : usuarioRepository.findById(idUsuario).map(Usuario::getNombreCompleto).orElse(null))
                .motivo(motivo)
                .fecha(LocalDateTime.now())
                .build());
    }
}
